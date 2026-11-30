// The message listener tests decode up to a minute of audio, far past Mocha's 2 s default per test
config.set({
    client: {
        mocha: {
            timeout: 60000
        }
    }
});
