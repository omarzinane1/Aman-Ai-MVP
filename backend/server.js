require('dotenv').config();
const express = require('express');
const cors = require('cors');
const { Pool } = require('pg');
const admin = require('firebase-admin');
const path = require('path');
const fs = require('fs');

const app = express();
app.use(cors());
app.use(express.json());

const crypto = require('crypto');

// Cryptographic hash helpers (100% dependency-free & secure PBKDF2)
function hashPin(pin) {
  const salt = crypto.randomBytes(16).toString('hex');
  const hash = crypto.pbkdf2Sync(pin, salt, 1000, 64, 'sha512').toString('hex');
  return `${salt}:${hash}`;
}

function verifyPin(pin, storedHash) {
  if (!storedHash || !storedHash.includes(':')) return false;
  const [salt, originalHash] = storedHash.split(':');
  const hash = crypto.pbkdf2Sync(pin, salt, 1000, 64, 'sha512').toString('hex');
  return hash === originalHash;
}

// In-memory PIN brute-force attempts tracking
const loginAttempts = new Map();

const fcmKeyPath = path.join(__dirname, 'fcm_key.json');
if (fs.existsSync(fcmKeyPath)) {
    admin.initializeApp({ credential: admin.credential.cert(require(fcmKeyPath)) });
} else {
    console.warn("fcm_key.json not found. Push notifications will be disabled.");
}

const pool = new Pool({
  user: process.env.DB_USER,
  host: process.env.DB_HOST,
  database: process.env.DB_NAME,
  password: process.env.DB_PASSWORD,
  port: 5432,
});

app.post('/api/v1/register', async (req, res) => {
  const { deviceId, pushToken, phone, username, pin } = req.body;
  try {
    const cleanPhone = phone ? phone.replace(/[\s-]/g, '') : null;
    
    let existingUser = null;
    if (cleanPhone) {
      const checkResult = await pool.query(
        "SELECT id, device_hash, recovery_pin_hash FROM users WHERE REGEXP_REPLACE(phone_number, '[\\s-]', '', 'g') = $1",
        [cleanPhone]
      );
      if (checkResult.rows.length > 0) {
        existingUser = checkResult.rows[0];
      }
    }

    if (existingUser) {
      // If same device, just update push token and username
      if (existingUser.device_hash === deviceId) {
        await pool.query(
          "UPDATE users SET push_token = $1, username = $2, phone_number = COALESCE($3, phone_number) WHERE id = $4",
          [pushToken, username || null, phone, existingUser.id]
        );
        return res.status(200).json({ status: 'registered' });
      } else {
        // Intercept with 403 status to request security recovery PIN
        return res.status(403).json({ 
          status: 'VERIFICATION_REQUIRED',
          message: 'Ce numéro de téléphone est déjà lié à un autre appareil. Veuillez entrer votre code PIN de sécurité.' 
        });
      }
    } else {
      // First time registration: hash PIN and insert new row
      const securePin = pin || '0000'; // fallback just in case
      const pinHash = hashPin(securePin);
      
      await pool.query(
        "INSERT INTO users (device_hash, push_token, phone_number, username, recovery_pin_hash) VALUES ($1, $2, $3, $4, $5) " +
        "ON CONFLICT (device_hash) DO UPDATE SET push_token = $2, phone_number = COALESCE($3, users.phone_number), username = COALESCE($4, users.username), recovery_pin_hash = $5",
        [deviceId, pushToken, phone, username || null, pinHash]
      );
    }
    res.status(201).json({ status: 'registered' });
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Internal Server Error' });
  }
});

app.post('/api/v1/register/verify-pin', async (req, res) => {
  const { deviceId, pushToken, phone, pin } = req.body;
  try {
    const cleanPhone = phone ? phone.replace(/[\s-]/g, '') : null;
    if (!cleanPhone) {
      return res.status(400).json({ error: 'Numéro de téléphone requis.' });
    }

    // Rate limiting check
    const attempts = loginAttempts.get(cleanPhone) || { count: 0, lockUntil: 0 };
    if (attempts.lockUntil > Date.now()) {
      const waitSeconds = Math.ceil((attempts.lockUntil - Date.now()) / 1000);
      return res.status(429).json({
        error: `Trop de tentatives. Veuillez réessayer dans ${waitSeconds} secondes.`
      });
    }

    const checkResult = await pool.query(
      "SELECT id, recovery_pin_hash FROM users WHERE REGEXP_REPLACE(phone_number, '[\\s-]', '', 'g') = $1",
      [cleanPhone]
    );

    if (checkResult.rows.length === 0) {
      return res.status(404).json({ error: 'Aucun compte associé à ce numéro.' });
    }

    const user = checkResult.rows[0];
    const isMatched = verifyPin(pin, user.recovery_pin_hash);

    if (!isMatched) {
      attempts.count++;
      if (attempts.count >= 5) {
        attempts.lockUntil = Date.now() + 15 * 60 * 1000; // 15 minutes lockout
        attempts.count = 0; // reset counter after lockout
        loginAttempts.set(cleanPhone, attempts);
        return res.status(429).json({
          error: 'Sécurité : 5 tentatives échouées. Compte verrouillé pour 15 minutes.'
        });
      }
      loginAttempts.set(cleanPhone, attempts);
      const remaining = 5 - attempts.count;
      return res.status(401).json({
        error: `Code PIN incorrect. Tentatives restantes : ${remaining}/5.`
      });
    }

    // Success! Clear attempts and transfer account to new device hash
    loginAttempts.delete(cleanPhone);
    await pool.query(
      "UPDATE users SET device_hash = $1, push_token = $2 WHERE id = $3",
      [deviceId, pushToken, user.id]
    );

    res.status(200).json({ status: 'registered', message: 'Transfert d\'appareil effectué avec succès !' });
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Internal Server Error' });
  }
});

app.get('/api/v1/users/search', async (req, res) => {
  const { phone } = req.query;
  try {
    const result = await pool.query(
      'SELECT device_hash as userId, push_token as pushToken FROM users WHERE phone_number = $1',
      [phone]
    );
    if (result.rows.length > 0) {
      res.json(result.rows[0]);
    } else {
      res.status(404).json({ error: 'User not found' });
    }
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Internal Server Error' });
  }
});

app.post('/api/v1/alerts', async (req, res) => {
  const { userId, riskLevel, location, scores, contacts } = req.body;
  try {
    await pool.query(
      'INSERT INTO alerts (user_hash, risk_level, lat, lon, scores) VALUES ($1, $2, $3, $4, $5)',
      [userId, riskLevel, location.lat, location.lon, JSON.stringify(scores)]
    );
    
    let senderName = 'Votre contact';
    try {
      const senderResult = await pool.query(
        'SELECT username FROM users WHERE device_hash = $1',
        [userId]
      );
      if (senderResult.rows.length > 0 && senderResult.rows[0].username) {
        senderName = senderResult.rows[0].username;
      }
    } catch (e) {
      console.error('Error fetching sender username:', e.message);
    }
    
    let pushSent = false;
    const deliveryReport = [];

    if (admin.apps.length > 0 && contacts && contacts.length > 0) {
      for (const c of contacts) {
        if (c.phone) {
          const cleanPhone = c.phone.replace(/[\s-]/g, '');
          try {
            const userResult = await pool.query(
              "SELECT push_token FROM users WHERE REGEXP_REPLACE(phone_number, '[\\s-]', '', 'g') = $1",
              [cleanPhone]
            );
            
            if (userResult.rows.length === 0) {
              deliveryReport.push({
                name: c.name || c.phone,
                phone: c.phone,
                status: 'NOT_REGISTERED',
                message: "N'a pas encore installé AMAN-AI."
              });
              continue;
            }

            let contactSent = false;
            let fcmError = null;

            for (const row of userResult.rows) {
              if (row.push_token) {
                try {
                  await admin.messaging().send({
                    token: row.push_token,
                    notification: {
                      title: 'AMAN-AI URGENCE !',
                      body: `${senderName} est en danger ! Niveau de risque : ${riskLevel}%.`
                    },
                    data: {
                      title: 'AMAN-AI URGENCE !', 
                      body: `${senderName} est en danger ! Niveau de risque : ${riskLevel}%.`,
                      userId: String(userId),
                      senderName: String(senderName),
                      riskLevel: String(riskLevel),
                      lat: String(location.lat),
                      lon: String(location.lon)
                    },
                    android: {
                      priority: "high"
                    }
                  });
                  pushSent = true;
                  contactSent = true;
                  console.log(`Push sent successfully to contact ${c.phone} with token: ${row.push_token}`);
                } catch (e) {
                  fcmError = e.message;
                  console.error(`Firebase push delivery failed for token ${row.push_token}:`, e.message);
                }
              }
            }

            if (contactSent) {
              deliveryReport.push({
                name: c.name || c.phone,
                phone: c.phone,
                status: 'DELIVERED',
                message: "Alerte d'urgence reçue !"
              });
            } else if (fcmError) {
              deliveryReport.push({
                name: c.name || c.phone,
                phone: c.phone,
                status: 'ERROR',
                message: `Erreur d'envoi FCM : ${fcmError}`
              });
            } else {
              deliveryReport.push({
                name: c.name || c.phone,
                phone: c.phone,
                status: 'NO_TOKEN',
                message: "Hors ligne ou sans jeton FCM."
              });
            }
          } catch (err) {
            console.error(`Failed to look up or send push to contact ${c.phone}:`, err.message);
            deliveryReport.push({
              name: c.name || c.phone,
              phone: c.phone,
              status: 'ERROR',
              message: `Erreur interne : ${err.message}`
            });
          }
        }
      }
    }
    
    res.status(200).json({ 
      success: true,
      message: pushSent ? 'Push envoyé' : 'Alerte enregistrée en base',
      deliveryReport: deliveryReport
    });
  } catch (err) {
    console.error(err);
    res.status(500).json({ 
      success: false,
      error: 'Internal Server Error' 
    });
  }
});

// --- ADMIN API & VIEW ROUTES ---
const ADMIN_PASSWORD = process.env.ADMIN_PASSWORD || 'AmanAiAdmin2026!';

const adminAuth = (req, res, next) => {
  const token = req.headers['x-admin-token'];
  if (token === ADMIN_PASSWORD) {
    next();
  } else {
    res.status(401).json({ error: 'Accès non autorisé. Token d\'administration invalide.' });
  }
};

app.get('/api/v1/admin/users', adminAuth, async (req, res) => {
  try {
    const result = await pool.query('SELECT * FROM users ORDER BY created_at DESC');
    res.json(result.rows);
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: err.message });
  }
});

app.get('/api/v1/admin/alerts', adminAuth, async (req, res) => {
  try {
    const result = await pool.query(`
      SELECT a.*, u.username as user_name, u.phone_number as user_phone
      FROM alerts a
      LEFT JOIN users u ON a.user_hash = u.device_hash
      ORDER BY a.created_at DESC
    `);
    res.json(result.rows);
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: err.message });
  }
});

app.post('/api/v1/admin/users/clear', adminAuth, async (req, res) => {
  try {
    await pool.query('TRUNCATE TABLE users, alerts CASCADE;');
    res.json({ success: true, message: 'All users and alerts deleted successfully.' });
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: err.message });
  }
});

app.post('/api/v1/admin/alerts/clear', adminAuth, async (req, res) => {
  try {
    await pool.query('TRUNCATE TABLE alerts CASCADE;');
    res.json({ success: true, message: 'All alerts deleted successfully.' });
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: err.message });
  }
});

app.get('/admin', (req, res) => {
  res.sendFile(path.join(__dirname, 'public', 'admin.html'));
});

app.get('/', (req, res) => {
  res.redirect('/admin');
});

app.listen(3000, () => console.log('Backend running on port 3000'));
