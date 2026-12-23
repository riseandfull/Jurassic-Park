package local.survival;

/** 体温读取沿用旧版 6、5、4、5、6 的五段划分。 */
final class TrailGauge {
    int previous=-1,flashUntil=-1;
    boolean rising;
    void reset(){previous=flashUntil=-1;rising=false;}
    static int icon(int body){return body<6?0:body>=20?2:1;}
    static float strength(int body){
        if(body<6)return (6-body)/6f;
        if(body<=10)return (11-body)/5f;
        if(body<=14)return 0;
        if(body<20)return (body-14)/5f;
        return (body-19)/6f;
    }
    static int inactive(float maximum,float absorption){
        // 先留出原版生命和金心所占的格子，兼容其他模组的生命加成。
        int used=(int)Math.ceil(maximum/2)+(int)Math.ceil(absorption/2);
        return Math.max(0,Math.min(10,10-used));
    }
    int update(int level,int tick){
        if(previous!=-1&&previous!=level){flashUntil=tick+16;rising=level>previous;}
        previous=level;
        int remaining=flashUntil-tick;
        return remaining>=1&&remaining<=16?remaining:0;
    }
}
