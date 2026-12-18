"""Package the repository HTML with the local Android TV adapter."""
from pathlib import Path
import re
here = Path(__file__).resolve().parent
parent = here.parent
source = parent / 'index.html'
if not source.exists():
    source = parent / 'source' / 'index.html'
s = source.read_text(encoding='utf-8')
s = re.sub('<link rel="stylesheet" href="https://fonts.googleapis.com/[^"]+">', "", s, count=1)
s = s.replace('if (window.speechSynthesis && typeof', 'if (window.ToddlerTvNative) {\n        ok = window.ToddlerTvNative.speak(text);\n      } else if (window.speechSynthesis && typeof', 1)
s = s.replace('try { if (window.speechSynthesis && (window.speechSynthesis.speaking || window.speechSynthesis.pending)) window.speechSynthesis.cancel(); } catch (_) {}', 'try { if (window.ToddlerTvNative) window.ToddlerTvNative.stop(); else if (window.speechSynthesis && (window.speechSynthesis.speaking || window.speechSynthesis.pending)) window.speechSynthesis.cancel(); } catch (_) {}', 1)
s = s.replace('  // Browser Back support:', "  window.__androidTvBack = function () {\n    if (state.screen === 'start') return false;\n    goBack(); render(); return true;\n  };\n\n  // Browser Back support:", 1)
s = s.replace('<head>', '<head>\n<meta http-equiv="Content-Security-Policy" content="default-src \'none\'; style-src \'unsafe-inline\'; script-src \'unsafe-inline\'; font-src file:; img-src data:">', 1)
(here / "assets").mkdir(exist_ok=True)
(here / "assets" / "index.html").write_text(s, encoding="utf-8")
