/**
 * Halo 2.28 起颜色、圆角统一取自宿主 design tokens（--ui-*），
 * 外观与 UITheme 变化时无需重新构建。
 * 以函数形式声明，保证 `bg-surface/50` 这类透明度修饰符生成合法的 color-mix。
 */
const token = (name) => ({ opacityValue }) =>
    opacityValue === undefined
        ? `var(${name})`
        : `color-mix(in oklab, var(${name}) calc(${opacityValue} * 100%), transparent)`

/** @type {import('tailwindcss').Config} */
export default {
    // 宿主使用 data-theme 标记浅色/深色外观，不再依赖 .dark 类
    darkMode: ["selector", '[data-theme="dark"]'],

    content: ['./src/**/*.{ts,tsx,vue}'],

    theme: {
        extend: {
            colors: {
                border: {
                    DEFAULT: token("--ui-color-border"),
                    strong: token("--ui-color-border-strong"),
                },
                input: token("--ui-color-input"),
                ring: token("--ui-color-ring"),
                background: token("--ui-color-background"),
                foreground: {
                    DEFAULT: token("--ui-color-foreground"),
                    secondary: token("--ui-color-foreground-secondary"),
                    muted: token("--ui-color-foreground-muted"),
                    subtle: token("--ui-color-foreground-subtle"),
                },
                surface: {
                    DEFAULT: token("--ui-color-surface"),
                    subtle: token("--ui-color-surface-subtle"),
                    muted: token("--ui-color-surface-muted"),
                    elevated: token("--ui-color-surface-elevated"),
                    hover: token("--ui-color-surface-hover"),
                    selected: token("--ui-color-surface-selected"),
                    pressed: token("--ui-color-surface-pressed"),
                    fill: token("--ui-color-surface-fill"),
                },
                primary: {
                    DEFAULT: token("--ui-color-primary"),
                    foreground: token("--ui-color-primary-foreground"),
                },
                secondary: {
                    DEFAULT: token("--ui-color-surface-muted"),
                    foreground: token("--ui-color-foreground"),
                },
                danger: {
                    DEFAULT: token("--ui-color-danger"),
                    foreground: token("--ui-color-danger-foreground"),
                },
                success: {
                    DEFAULT: token("--ui-color-success"),
                    foreground: token("--ui-color-success-foreground"),
                },
                warning: {
                    DEFAULT: token("--ui-color-warning"),
                    foreground: token("--ui-color-warning-foreground"),
                },
                info: {
                    DEFAULT: token("--ui-color-info"),
                    foreground: token("--ui-color-info-foreground"),
                },
                muted: {
                    DEFAULT: token("--ui-color-surface-muted"),
                    foreground: token("--ui-color-foreground-muted"),
                },
                accent: {
                    DEFAULT: token("--ui-color-surface-muted"),
                    foreground: token("--ui-color-foreground"),
                },
                popover: {
                    DEFAULT: token("--ui-color-surface-elevated"),
                    foreground: token("--ui-color-foreground"),
                },
                card: {
                    DEFAULT: token("--ui-color-surface"),
                    foreground: token("--ui-color-foreground"),
                },
            },
            borderRadius: {
                base: "var(--ui-radius)",
                xl: "var(--ui-radius-xl)",
                lg: "var(--ui-radius-lg)",
                md: "var(--ui-radius-md)",
                sm: "var(--ui-radius-sm)",
            },
        },
    },
    plugins: [],
}
