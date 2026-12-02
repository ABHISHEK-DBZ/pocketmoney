const fs = require("fs");
const webpack = require("webpack");

config.resolve = config.resolve || {};
config.resolve.fallback = Object.assign({}, config.resolve.fallback, {
    fs: false,
    path: false,
    crypto: false,
});

config.plugins = config.plugins || [];
config.plugins.push({
    apply(compiler) {
        compiler.hooks.thisCompilation.tap("CopySqlJsWasmPlugin", (compilation) => {
            compilation.hooks.processAssets.tap(
                {
                    name: "CopySqlJsWasmPlugin",
                    stage: webpack.Compilation.PROCESS_ASSETS_STAGE_ADDITIONAL,
                },
                () => {
                    const wasmPath = require.resolve("sql.js/dist/sql-wasm.wasm");
                    if (!compilation.getAsset("sql-wasm.wasm")) {
                        compilation.emitAsset(
                            "sql-wasm.wasm",
                            new webpack.sources.RawSource(fs.readFileSync(wasmPath))
                        );
                    }
                }
            );
        });
    },
});
