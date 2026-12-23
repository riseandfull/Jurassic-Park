"""补充原实例 backpacks.cfg 在物品扁平化后漏掉的默认收纳范围。"""
import json


def pack(ctx):
    current, write = ctx['current'], ctx['js']
    # 旧版的 wool、carpet 等物品只写了 id，表示所有元数据。
    colors = ('white orange magenta light_blue yellow lime pink gray light_gray cyan '
              'purple blue brown green red black').split()
    def minecraft(names):
        return ['minecraft:' + name for name in names.split()]

    additions = {
        'digger': [
            'forestry:bronze_shovel', 'forestry:broken_bronze_shovel', 'forestry:kit_shovel',
            *minecraft('dirt coarse_dirt podzol')
        ],
        'forester': [
            '#minecraft:leaves',
            *minecraft('dandelion blue_orchid allium azure_bluet red_tulip orange_tulip '
                       'white_tulip pink_tulip oxeye_daisy lilac tall_grass large_fern '
                       'rose_bush peony fern dead_bush')
        ],
        'hunter': [
            *minecraft('ink_sac wither_skeleton_skull zombie_head player_head creeper_head '
                       'dragon_head cooked_salmon'),
            *['minecraft:' + c + '_wool' for c in colors]
        ],
        'builder': [
            '#forge:storage_blocks', '#forge:fence_gates/wooden',
            *minecraft('mossy_stone_bricks cracked_stone_bricks chiseled_stone_bricks '
                       'chiseled_quartz_block quartz_pillar mossy_cobblestone_wall '
                       'smooth_stone_slab petrified_oak_slab cobblestone_slab brick_slab '
                       'stone_brick_slab nether_brick_slab quartz_slab red_sandstone_slab'),
            *['minecraft:' + c + '_' + part for part in ('carpet', 'terracotta') for c in colors]
        ]
    }
    # 允许列表为增量。保留官方额外收纳项，所有排除标签及原本空白的冒险包由原版与玩家数据包控制。
    for name, values in additions.items():
        path = 'data/forestry/tags/items/backpack/allow/' + name + '.json'
        base = set(json.loads(current.read(path))['values'])
        write(path, {'replace': False, 'values': sorted(set(values) - base)})

