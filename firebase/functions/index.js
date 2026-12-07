const functions = require('firebase-functions');
const admin = require('firebase-admin');
admin.initializeApp();
const db = admin.firestore();

// Cloud Function appelable depuis l'application Android
exports.sendAlert = functions.https.onCall(async (data, context) => {
  const { riskLevel, location, scores, contacts } = data;
  const userId = context.auth ? context.auth.uid : 'anonymous';

  // Generate Risk Report String
  const report = `⚠️ AMAN-AI EMERGENCY: Risk Level ${riskLevel}% (Audio: ${(scores.audio * 100).toFixed(0)}%, Motion: ${(scores.motion * 100).toFixed(0)}%).
Location: https://www.google.com/maps?q=${location.lat},${location.lon}`;

  // Save to Firestore
  const alertRef = await db.collection('alerts').add({
    userId,
    riskLevel,
    location: new admin.firestore.GeoPoint(location.lat, location.lon),
    scores,
    contacts,
    report,
    timestamp: admin.firestore.FieldValue.serverTimestamp()
  });

  // Collect FCM tokens for these specific contacts
  let tokens = [];
  if (context.auth) {
    const userDoc = await db.collection('users').doc(userId).get();
    if (userDoc.exists && userDoc.data().fcmTokens) {
      tokens = userDoc.data().fcmTokens;
    }
  }

  let pushSent = false;
  if (tokens.length > 0) {
    const message = {
      notification: { 
        title: '🚨 AMAN-AI Emergency', 
        body: `Emergency detected! Risk: ${riskLevel}%` 
      },
      data: {
        alertId: alertRef.id,
        report: report,
        lat: location.lat.toString(),
        lon: location.lon.toString()
      },
      tokens: tokens
    };
    const response = await admin.messaging().sendMulticast(message);
    pushSent = response.successCount > 0;
  }

  // SMS Simulation logging to Firestore
  await db.collection('sent_sms').add({
    alertId: alertRef.id,
    report,
    recipientCount: contacts.length,
    recipients: contacts,
    timestamp: admin.firestore.FieldValue.serverTimestamp()
  });

  console.log(`[SMS Simulation] Sending report to ${contacts.length} contacts:`, report);

  return { alertId: alertRef.id, pushSent, report };
});
