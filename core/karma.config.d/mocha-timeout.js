// The pairing tests decode several seconds of sound per try, past Mocha's 2 s default per test
config.set({
    client: {
        mocha: {
            timeout: 60000
        }
    }
});
