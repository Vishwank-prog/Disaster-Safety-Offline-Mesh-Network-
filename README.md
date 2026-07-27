# OfflineMesh SOS (starter)

This is a starter Android app that demonstrates offline phone-to-phone SOS messaging using Google Nearby Connections.

How it works
- Each device runs MeshService which advertises and discovers peers.
- When user presses SOS button, the app collects location and creates a JSON SOS payload with a UUID and TTL.
- Each device floods newly-seen messages to all connected peers until TTL=0.
- Duplicate messages are suppressed by message id.

Build & test
1. Open in Android Studio.
2. Add the code shown (or clone your repo).
3. Build and install on multiple Android devices with Play Services.
4. Run app on several phones; press SOS on one — others should log/receive the message and forward it.

Next steps (production)
- Add UI to list incoming SOS messages and allow responders to acknowledge.
- Persist seen message IDs with expiry timestamps so memory isn't unbounded.
- Add encryption and message signing (e.g., pre-shared keys or public-key) to prevent spoofing.
- Integrate a rescue-server uploader that sends collected SOSes when any device gets an internet connection.
- Improve topology (avoid blind flooding by adding neighbor tables / gossip with selective forwarding / store-carry-forward).
- Add power-management and OEM-specific handling to reduce process-kill.
