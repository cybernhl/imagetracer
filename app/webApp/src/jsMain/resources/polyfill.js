// Polyfill for os.tmpdir used by okio
if (typeof globalThis !== 'undefined') {
    if (typeof globalThis.os === 'undefined') {
        globalThis.os = {
            tmpdir: function() { return "/tmp"; },
            platform: function() { return "browser"; }
        };
    }
}
