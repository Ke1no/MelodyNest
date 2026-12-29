# Local catalog API

From the repository root, run the following commands with Node.js and npm installed.

```sh
cd mock-api
npm ci
npm start
```

The server listens on `127.0.0.1:3001`. The [sample catalog](db.json) exposes `GET /tracks` and `GET /albums`. A track with `audioUrl: null` plays the bundled sample.

- **Android Emulator.** The debug app reaches the host at `http://10.0.2.2:3001/`. Select **Refresh mock API** to load the catalog.
- **USB device.** Run `adb reverse tcp:3001 tcp:3001`, set the [debug base URL](../app/build.gradle.kts) to `http://127.0.0.1:3001/` and rebuild.

Cleartext HTTP is enabled only for debug builds. The release configuration uses a placeholder HTTPS URL.
