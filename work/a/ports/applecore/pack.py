"""AppleCore 1.16.5 资源，仅从本机原包提取图标。"""
from pathlib import Path
import json


def pack(data, old):
    data['assets/applecore/textures/icons.png'] = old.read('assets/applecore/textures/icons.png')
    language = {
        'applecore.nutrition': ('§6饥饿值 %s  ·  饱和度 %s', '§6Hunger %s  ·  Saturation %s'),
        'applecore.debug': ('饥饿值 %s  饱和度 %s  耗尽 %s/%s', 'Hunger %s  Saturation %s  Exhaustion %s/%s'),
        'applecore.commands.hunger.set.hunger.to': ('已将 %s 的饥饿值设为 %s', 'Set hunger of %s to %s')
    }
    for i, loc in enumerate(('zh_cn', 'en_us')):
        path = 'assets/applecore/lang/' + loc + '.json'
        strings = json.loads(data.get(path, b'{}'))
        strings.update({key: value[i] for key, value in language.items()})
        data[path] = json.dumps(strings, ensure_ascii=False).encode('utf8')
    script = Path(__file__).with_name('applecore.js')
    if script.is_file():
        data['META-INF/coremods.json'] = b'{"applecore_food":"applecore.js"}'
        data['applecore.js'] = script.read_bytes()
