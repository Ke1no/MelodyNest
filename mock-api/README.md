# Local catalog API

From the repository root, run the following commands with Node.js and npm installed.

```sh
cd mock-api
npm ci
npm start
```

The server listens on `127.0.0.1:3001`. The [sample catalog](db.json) exposes `GET /tracks` and `GET /albums`. A track with `audioUrl: null` plays the bundled sample.

- **Android Emulator.** The debug app reaches the host at `http://10.0.2.2:3001/`. Open the Feed overflow menu and select **Refresh mock API** to load the catalog.

The debug configuration permits cleartext traffic only to the emulator host. Release builds hide this development action. The mock API is optional and does not serve the Ktor library.
