// Decoding long recordings blocks the browser for seconds on CI
config.set({
    browserNoActivityTimeout: 120000,
    browserDisconnectTimeout: 60000,
    pingTimeout: 60000,
    client: {
        mocha: {
            timeout: 60000
        }
    }
});
