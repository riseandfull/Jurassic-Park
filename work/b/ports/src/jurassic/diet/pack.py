"""饮食模组的构建依赖与本地资源。"""
import json
import os
from pathlib import Path
from zipfile import ZipFile


def api(base):
    # 只参加编译，实际的类在 AppleCore 模组内。
    root = Path(os.environ.get('JURASSIC_APPLECORE_SRC', base.parent.parent / 'a/ports/applecore'))
    return [str(p) for p in sorted(root.glob('*.java')) if 'package squeek.applecore.api' in p.read_text('utf-8-sig')]


def pack(data, original):
    dep = b'\n[[dependencies.jurassic_diet]]\nmodId="applecore"\nmandatory=true\nversionRange="[1,)"\nordering="AFTER"\nside="BOTH"\n'
    data['META-INF/mods.toml'] += dep
    a = 'assets/jurassic_diet/'
    def put(key, obj):
        data[a + key + '.json'] = json.dumps(obj, ensure_ascii=False, separators=(',', ':')).encode('utf8')
    with ZipFile(original / 'The-Spice-Of-Life-Mod-1.10.2.jar') as old:
        for x in ('icons.png', 'gui/foodcontainer.png'):
            data[a + 'textures/' + x] = old.read('assets/spiceoflife/textures/' + x)
        for name in ('lunch_bag', 'lunch_box'):
            model = json.loads(data[a + 'models/item/' + name + '.json'])
            model['overrides'] = []
            for i, state in enumerate(('_open_empty', '_open_full'), start=1):
                key = name + state
                data[a + 'textures/item/' + key + '.png'] = old.read('assets/spiceoflife/textures/items/' + name.replace('_', '') + state + '.png')
                put('models/item/' + key, {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'jurassic_diet:item/' + key}})
                model['overrides'].append({'predicate': {'jurassic_diet:open': i}, 'model': 'jurassic_diet:item/' + key})
            put('models/item/' + name, model)

    labels = {
        'reset': ('已清空 %s 的饮食记录。', 'Cleared food history for %s.'),
        'reloaded': ('饮食设置已重载，启用 %s 个食物组。', 'Reloaded diet settings and %s food groups.'),
        'open': ('§a已打开 · %s 格 · 按住右键进食', '§aOpen · %s slots · Hold use to eat'),
        'closed': ('§7已合上 · %s 格 · 右键存取食物', '§7Closed · %s slots · Use to manage food'),
        'help': ('§7潜行右键切换开合', '§7Sneak and use to open or close'),
        'repack': ('§7右键箱子换餐，优先选择不同种类', '§7Use on storage to repack a varied meal'),
        'repacked': ('已换餐 · 使用 %s / %s 格', 'Repacked · %s / %s slots filled'),
        'spill': ('§6跳跃有 %s%% 的概率洒落一份，疾跑时翻倍', '§6Jumping may spill one serving (%s%%, doubled when sprinting)'),
        'contains': ('§7  %s × %s', '§7  %s × %s'),
        'next': ('§a下一餐 · %s', '§aNext meal · %s'),
        'limit': ('每格最多 %s 份', 'Max. %s per slot'),
        'exempt': ('§7不参与营养递减', '§7Exempt from diminishing returns'),
        'group': ('§7食物组 · %s §7（%s 次）', '§7Food group · %s §7(%s eaten)'),
        'grace': ('§7再吃 %s 餐后开始计算营养递减', '§7Diminishing returns start after %s more meals'),
        'value': ('§7营养 %s §7· 恢复 %s 点饥饿值', '§7Nutrition %s §7· Restores %s hunger'),
        'time': ('§7最近 %s 天吃过 %s 次', '§7Eaten %2$s times in %1$s days'),
        'units': ('§7最近恢复的 %s 点饥饿值中吃过 %s 次', '§7Eaten %2$s times in the last %1$s hunger restored'),
        'meals': ('§7最近 %s 餐吃过 %s 次', '§7Eaten %2$s times in the last %1$s meals'),
        'duration': ('§7进食用时 %s 秒', '§7Eating time · %s s'),
        'newfood': ('§7最近未吃过 · 按住 Shift 查看详情', '§7Not eaten recently · Hold Shift for details'),
        'details': ('§7按住 Shift 查看详情', '§7Hold Shift for details'),
        'mealNo': ('第 %s 餐', 'Meal %s'),
        'age': ('§7于 %s 个游戏日前食用', '§7Eaten %s days ago'),
        'mealValues': ('§6当时营养 · 饥饿 %s / 饱和 %s', '§6Food values · %s hunger / %s saturation'),
        'actual': ('§7实际增加 · 饥饿 %s / 饱和 %s', '§7Restored · %s hunger / %s saturation'),
        'expiresTime': ('§b再过 %s 个游戏日移出记录', '§bExpires in %s days'),
        'expiresUnits': ('§b再恢复 %s 点饥饿值移出记录', '§bExpires after %s hunger restored'),
        'expiresMeals': ('§b再吃 %s 餐移出记录', '§bExpires in %s meals'),
        'newest': ('最新在前', 'Newest'),
        'oldest': ('最早在前', 'Oldest'),
        'empty': ('还没有近期记录', 'No recent meals'),
        'emptyHint': ('吃点东西再来看看', 'Eat to start a log'),
        'all': ('共 %s 餐', '%s meals'),
        'flip': ('点击或按 R 切换顺序，滚轮翻页', 'Click or press R to reverse. Scroll to turn pages.')
    }
    for i, locale in enumerate(('zh_cn', 'en_us')):
        key = 'lang/' + locale
        strings = json.loads(data[a + key + '.json'])
        for obsolete in ('recent', 'storage', 'journal'):
            strings.pop('jurassic_diet.' + obsolete, None)
        strings.update({'jurassic_diet.' + k: v[i] for k, v in labels.items()})
        put(key, strings)
