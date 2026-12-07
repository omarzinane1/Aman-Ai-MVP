function createSendAlertHandler({ db, GeoPoint, serverTimestamp, sendMulticast }) {
  return async (data, context) => {
    const { riskLevel, location, scores, contacts } = data;
    const userId = context.auth ? context.auth.uid : 'anonymous';

    const report = `⚠️ AMAN-AI EMERGENCY: Risk Level ${riskLevel}% (Audio: ${(scores.audio * 100).toFixed(0)}%, Motion: ${(scores.motion * 100).toFixed(0)}%).\nLocation: https://www.google.com/maps?q=${location.lat},${location.lon}`;

    const alertRef = await db.collection('alerts').add({
      userId,
      riskLevel,
      location: new GeoPoint(location.lat, location.lon),
      scores,
      contacts,
      report,
      timestamp: serverTimestamp()
    });

    let tokens = [];
    if (context.auth) {
      const userDoc = await db.collection('users').doc(userId).get();
      if (userDoc.exists && userDoc.data().fcmTokens) {
        tokens = userDoc.data().fcmTokens;
      }
    }

    let pushSent = false;
    if (tokens.length > 0) {
      const response = await sendMulticast({
        notification: {
          title: '🚨 AMAN-AI Emergency',
          body: `Emergency detected! Risk: ${riskLevel}%`
        },
        data: {
          alertId: alertRef.id,
          report,
          lat: location.lat.toString(),
          lon: location.lon.toString()
        },
        tokens
      });
      pushSent = response.successCount > 0;
    }

    await db.collection('sent_sms').add({
      alertId: alertRef.id,
      report,
      recipientCount: contacts.length,
      recipients: contacts,
      timestamp: serverTimestamp()
    });

    console.log(`[SMS Simulation] Sending report to ${contacts.length} contacts:`, report);
    return { alertId: alertRef.id, pushSent, report };
  };
}

module.exports = { createSendAlertHandler };
