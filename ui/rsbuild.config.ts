import { rsbuildConfig } from '@halo-dev/ui-plugin-bundler-kit/rsbuild';
import Icons from "unplugin-icons/rspack";
import { pluginSass } from "@rsbuild/plugin-sass";
import type { RsbuildConfig } from "@rsbuild/core";

// Halo 2.28 起前端产物走 ESM：requires >= 2.26 时 bundler-kit 会自动选择 ESM，
// 并额外产出 ui-plugin.json（入口脚本 + 单一入口样式表），资源需放到 resources/main/ui。
export default rsbuildConfig({
  manifestPath: '../src/main/resources/plugin.yaml',
  rsbuild: {
    resolve: {
      alias: {
        "@": "./src",
      },
    },
    plugins: [pluginSass()],
    tools: {
      rspack: {
        plugins: [Icons({ compiler: "vue3" })],
      },
    },
  },
}) as RsbuildConfig
