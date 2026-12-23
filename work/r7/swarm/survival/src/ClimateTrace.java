package local.survival;

import net.minecraft.network.PacketBuffer;

/** 只在请求体温详情时随实际采样收集变化量。最后一行为叠加后、上下限修正前的值。 */
final class ClimateTrace {
    enum Source {
        BASE("平衡值"), BIOME("群系温度"), HUMIDITY("群系湿度"), ALTITUDE("海拔"),
        ARMOR("盔甲"), RUN("疾跑"), HEALTH("生命值"), BLOCKS("周围热源"),
        WET("淋雨或入水"), SNOW("降雪"), TIME("昼夜"), SEASON("季节"), COIL("室内线圈");
        final String label;
        Source(String label){this.label=label;}
    }
    static final Source[] ROWS=Source.values();
    static volatile ClimateTrace client;
    final boolean visible;
    final int[] targetParts=new int[ROWS.length],intervalParts=new int[ROWS.length];
    int body,timer,rawTarget,rawInterval;
    ClimateTrace(boolean visible){this.visible=visible;}
    void step(Source s,int target,int interval){
        targetParts[s.ordinal()]=target-rawTarget;
        intervalParts[s.ordinal()]=interval-rawInterval;
        rawTarget=target;rawInterval=interval;
    }
    int target(){return Climate.clamp(rawTarget);}
    int interval(){return Math.max(20,rawInterval);}
    void encode(PacketBuffer b){
        b.writeBoolean(visible);
        if(!visible)return;
        b.writeByte(body);b.writeInt(timer);
        for(int i=0;i<ROWS.length;i++){b.writeInt(targetParts[i]);b.writeInt(intervalParts[i]);}
    }
    static ClimateTrace decode(PacketBuffer b){
        ClimateTrace t=new ClimateTrace(b.readBoolean());
        if(!t.visible)return t;
        t.body=b.readUnsignedByte();t.timer=b.readInt();
        for(int i=0;i<ROWS.length;i++){
            t.rawTarget+=t.targetParts[i]=b.readInt();
            t.rawInterval+=t.intervalParts[i]=b.readInt();
        }
        return t;
    }
}
