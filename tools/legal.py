"""Bundle the local license notices, terms and privacy text for the offline viewer."""
import html,json
from pathlib import Path
root=Path(__file__).resolve().parents[1]
assets=root/'app/src/main/assets'
def notice(title,path):
    return '<details><summary>'+html.escape(title)+'</summary><pre style="white-space:pre-wrap;font-size:12px">'+html.escape(path.read_text())+'</pre></details>'
data={'privacy':''.join('<p>'+html.escape(x)+'</p>' for x in (root/'PRIVACY.md').read_text().strip().split('\n\n')[1:])}
data['terms']=''.join('<p>'+html.escape(x)+'</p>' for x in (root/'TERMS_OF_SERVICE.md').read_text().strip().split('\n\n')[1:])
data['licenses']=notice('KeepSake and dependencies',root/'NOTICE')+notice('Apache License 2.0',root/'LICENSE')
for p in sorted((assets/'fonts').glob('*-OFL.txt')):
    data['licenses']+=notice(p.stem[:-4].title(),p)
(assets/'legal.js').write_text('const legalText='+json.dumps(data,ensure_ascii=False)+';\n')
