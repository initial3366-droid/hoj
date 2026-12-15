const CompressionPlugin = require('compression-webpack-plugin')
const { EsbuildPlugin } = require('esbuild-loader')
const webpack = require('webpack')
const useCdn = process.env.VUE_APP_LOCAL_ASSETS !== 'true'
const production = process.env.NODE_ENV === 'production'

const cdn = {
  externals: {
    vue: 'Vue',
    'vue-router':'VueRouter',
    vuex:'Vuex',
    'element-ui':'ELEMENT',
    'highlight.js': 'hljs',
    "moment": "moment",
    'vue-echarts': 'VueECharts',
    "echarts":"echarts",
    katex:'katex',
    'muse-ui':'MuseUI',
    jquery:'$',
  },
 css: [
      "https://cdnjs.cloudflare.com/ajax/libs/element-ui/2.14.0/theme-chalk/index.min.css",
      "https://cdnjs.cloudflare.com/ajax/libs/github-markdown-css/4.0.0/github-markdown.min.css",
      "https://cdnjs.cloudflare.com/ajax/libs/KaTeX/0.12.0/katex.min.css",
      "https://cdnjs.cloudflare.com/ajax/libs/muse-ui/3.0.2/muse-ui.min.css"
  ],
  js: [
      "https://cdnjs.cloudflare.com/ajax/libs/vue/2.7.16/vue.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/vue-router/3.2.0/vue-router.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/element-ui/2.15.3/index.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/highlight.js/10.3.2/highlight.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/moment.js/2.29.1/moment.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/moment.js/2.29.1/locale/zh-cn.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/moment.js/2.29.1/locale/en-gb.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/moment.js/2.29.1/locale/ja.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/moment.js/2.29.1/locale/ko.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/echarts/4.9.0-rc.1/echarts.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/vue-echarts/5.0.0-beta.0/vue-echarts.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/vuex/3.5.1/vuex.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/KaTeX/0.12.0/katex.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/KaTeX/0.12.0/contrib/auto-render.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/muse-ui/3.0.2/muse-ui.min.js",
      "https://cdnjs.cloudflare.com/ajax/libs/jquery/3.5.1/jquery.min.js"
  ]
}


module.exports = {
  publicPath: '/',
  assetsDir: 'assets',
  productionSourceMap: false,
  devServer: {
    open: true,
    host: '0.0.0.0',
    port: 8066,
    proxy: { '/api': { target: 'http://localhost:6688', changeOrigin: true } }
  },
  chainWebpack(config) {
    config.plugins.delete('prefetch')
    config.module.rule('fonts').set('parser', { dataUrlCondition: { maxSize: 4096 } })
    if (useCdn) {
      config.plugin('html').tap(args => {
        args[0].cdn = cdn
        return args
      })
      config.externals(cdn.externals)
    } else {
      config.entry('app')
        .prepend(require.resolve('mavon-editor/dist/markdown/github-markdown.min.css'))
        .prepend(require.resolve('muse-ui/dist/muse-ui.css'))
        .prepend(require.resolve('element-ui/lib/theme-chalk/index.css'))
    }
    if (production) {
      config.optimization.minimizers.delete('terser')
      config.optimization.minimizer('javascript').use(EsbuildPlugin, [{ target: 'es2017' }])
      config.plugin('gzip').use(CompressionPlugin, [{
        test: /[.](js|css|html|svg|json)$/, threshold: 4096, minRatio: 0.9
      }])
    }
  },
  configureWebpack(config) {
    config.cache = { type: 'filesystem', name: [config.mode, useCdn ? 'cdn' : 'local'].join('-'), buildDependencies: { config: [__filename] } }
    config.plugins.push(new webpack.ContextReplacementPlugin(/moment[/\\]locale$/, /^(?:[.]\/)?(zh-cn|zh-tw|en-gb|ko|ja)$/))
    if (process.env.ANALYZE === 'true') {
      const { BundleAnalyzerPlugin } = require('webpack-bundle-analyzer')
      config.plugins.push(new BundleAnalyzerPlugin())
    }
  }
}
