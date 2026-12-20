import katex from 'katex'
import markdownItKatex from '@iktakahiro/markdown-it-katex'
import renderMathInElement from 'katex/contrib/auto-render/auto-render'
import 'katex/dist/katex.min.css'

function _ () {
}

const defaultOptions = {
  errorCallback: _,
  throwOnError: false,
  delimiters: [
    {left: '$$', right: '$$', display: true},
    {left: '$', right: '$', display: false},
    {left: '\\[', right: '\\]', display: true},
    {left: '\\(', right: '\\)', display: false}
  ],
  ignoredTags: ['script', 'noscript', 'style', 'textarea', 'pre', 'code', 'option'],
  ignoredClasses: ['katex', 'katex-display', 'katex-error', 'math-delimiter']
}

function render (el, binding) {
  renderMathInElement(el, Object.assign({}, defaultOptions, binding.value && binding.value.options))
}

// Find the first unescaped closing pair, respecting Markdown's current token boundary.
function closingPair (text, start, limit) {
  for (let i = start; i < limit - 1; i++) {
    if (text[i] === '\\') i++
    else if (text[i] === '$' && text[i + 1] === '$') return i
  }
  return -1
}

function displayInParagraph (state, silent) {
  if (!state.src.startsWith('$$', state.pos)) return false
  const start = state.pos + 2
  const end = closingPair(state.src, start, state.posMax)
  const content = end < 0 ? '' : state.src.slice(start, end).trim()
  if (!content) {
    // Keep an unfinished pair literal during the DOM auto-render pass.
    if (!silent) state.push('math_delimiter', 'span', 0)
    state.pos = start
    return true
  }
  if (!silent) state.push('display_math', 'math', 0).content = content
  state.pos = end + 2
  return true
}

// Only consume a block when the closing pair ends its line. Mixed prose
// belongs to the inline parser, and an unfinished draft stays editable text.
function displayBlock (state, start, end, silent) {
  const { src, bMarks, eMarks, tShift, blkIndent } = state
  if (!src.startsWith('$$', bMarks[start] + tShift[start])) return false
  for (let line = start; line < end; line++) {
    const pos = bMarks[line] + tShift[line]
    if (pos === eMarks[line] || tShift[line] < blkIndent) return false
    const close = closingPair(src, pos + (line === start ? 2 : 0), eMarks[line])
    if (close < 0) continue
    if (src.slice(close + 2, eMarks[line]).trim()) return false
    const content = state.getLines(start, line + 1, blkIndent, false).trim().slice(2, -2).trim()
    if (!content) return false
    if (!silent) {
      const token = state.push('math_block', 'math', 0)
      token.content = content
      token.map = [start, line + 1]
      state.line = line + 1
    }
    return true
  }
  return false
}

export function markdownMath (md) {
  // Mavon already registered rules backed by window.katex. Disable them
  // before installing the project's local KaTeX rules with the same names.
  md.inline.ruler.disable('math_inline')
  md.block.ruler.disable('math_block')
  md.use(markdownItKatex)
  md.block.ruler.at('math_block', displayBlock, {
    alt: ['paragraph', 'reference', 'blockquote', 'list']
  })
  md.inline.ruler.before('math_inline', 'display_math', displayInParagraph)
  md.renderer.rules.math_delimiter = () => '<span class="math-delimiter">$$</span>'
  md.renderer.rules.display_math = (tokens, index) =>
    katex.renderToString(tokens[index].content, { displayMode: true, throwOnError: false })
}

export default {
  install: function (Vue, options) {
    Vue.directive('katex', {
      bind: render,
      componentUpdated: render
    })
  }
}
