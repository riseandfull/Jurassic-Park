"""把 JourneyMap 5.2 可直接对应的用户选项合并到 6.0 初始配置。仅输出到单独暂存目录。"""
from pathlib import Path
import argparse
import json

ROOT=Path(__file__).resolve().parent
FILES={
    "core":{"themeName":"Purist","cacheAnimalsData":"3000","cacheVillagersData":"2000",
            "renderDistanceCaveMax":"0","renderDistanceSurfaceMax":"0"},
    "fullmap":{"fontScale":"1.0"},
    "minimap":{"orientation":"North","fontScale":"1.0","compassFontScale":"1.0","infoSlotFontScale":"1.0"},
    "minimap2":{"orientation":"North","fontScale":"1.0","compassFontScale":"1.0","infoSlotFontScale":"1.0"},
    "waypoint":{"beaconEnabled":"true"}
}


def parse(path):
    raw=path.read_text(encoding="utf-8-sig")
    head,sep,body=raw.partition("{")
    return head,json.loads(sep+body)


def merge(old,new,defaults):
    """保留新版已有非默认值，避免把脚本当成重置工具。"""
    changes=[]
    for key,default in defaults.items():
        if new.get(key)!=default:
            continue
        value=old.get("fontScale" if key=="infoSlotFontScale" else key)
        if value is None:
            continue
        if key.endswith("Scale"):
            value=str(float(value))
            if not .5<=float(value)<=4:
                continue
        if value!=new[key]:
            new[key]=value
            changes.append(key)
    return changes


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--original",type=Path,required=True,help="原整合包 .minecraft 路径")
    parser.add_argument("--current",type=Path,required=True,help="1.16.5 已启动实例路径，只读")
    parser.add_argument("--out",type=Path,default=ROOT/"staging",help="独立暂存目录")
    args=parser.parse_args()
    src=args.original/"journeymap/config/5.2"
    current=args.current/"journeymap/config/6.0"
    dst=args.out/"journeymap/config/6.0"
    if dst.resolve() in (src.resolve(),current.resolve()):
        parser.error("请将输出放入独立暂存目录")
    dst.mkdir(parents=True,exist_ok=True)
    for group,defaults in FILES.items():
        name="journeymap."+group+".config"
        _,old=parse(src/name)
        head,new=parse(current/name)
        if not str(old.get("configVersion")).startswith("5.2.") or not str(new.get("configVersion")).startswith("6.0."):
            raise ValueError("版本不匹配 "+name)
        changes=merge(old,new,defaults)
        # 不搬运世界数据、个人航点或网络配置。新版缩放、渲染延迟使用新的单位和范围。
        path=dst/name
        path.write_text(head+json.dumps(new,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
        assert parse(path)[1]==new
        assert merge(old,new,defaults)==[]
        print(group,"、".join(changes) or "无需调整")


if __name__=="__main__":
    main()

