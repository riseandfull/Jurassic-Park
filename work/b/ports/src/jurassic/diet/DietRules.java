package jurassic.diet;

import java.io.IOException;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.google.gson.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraftforge.fml.loading.FMLPaths;
import squeek.applecore.api.food.FoodValues;

/** 兼容原 SpiceOfLife.cfg。服务端同步计算规则，左键切换仅取本地配置。 */
final class DietRules {
    static final int MAX_ROWS=512;
    static final String[] DEFAULTS={
        "B:food.modifier.enabled=true",
        "B:left.click.opens.food.containers=false",
        "B:affect.food.hunger.values=true",
        "B:affect.food.saturation.modifiers=false",
        "B:affect.negative.food.hunger.values=false",
        "B:affect.negative.food.saturation.modifiers=false",
        "B:clear.history.after.food.eaten.threshold.reached=false",
        "D:food.containers.chance.to.drop.food=0.25",
        "I:food.containers.max.stacksize=2",
        "I:food.eating.duration.max=0",
        "D:food.eating.speed.modifier=1.0",
        "I:food.history.length=12",
        "B:food.history.persists.through.death=false",
        "S:food.hunger.rounding.mode=round",
        "S:food.modifier.formula="+Formula.DEFAULT,
        "B:give.food.journal.as.starting.item=false",
        "B:give.food.journal.on.dimishing.returns.start=false",
        "I:new.player.food.eaten.threshold=6",
        "B:use.food.groups.as.whitelists=false",
        "B:use.hunger.restored.for.food.history.length=false",
        "B:use.time.for.food.history.length=false",
        "B:use.time.progress.time.while.logged.off=false"
    };
    final CompoundNBT packet;
    final boolean enabled,leftClick,affectHunger,affectSat,negativeHunger,negativeSat,clearAtGrace,
        persist,journalStart,journalGrace,whitelist,byHunger,byTime,offline;
    final int perSlot,maxDuration,length,grace;
    final double spill,speed;
    final String rounding;
    final Formula formula;
    final List<FoodGroup> groups=new ArrayList<>();
    DietRules(CompoundNBT cfg){
        packet=cfg;
        enabled=flag(0);leftClick=flag(1);affectHunger=flag(2);affectSat=flag(3);
        negativeHunger=flag(4);negativeSat=flag(5);clearAtGrace=flag(6);
        spill=number(7,0,1);perSlot=(int)number(8,1,64);maxDuration=(int)number(9,0,Integer.MAX_VALUE);
        speed=number(10,0,1000);length=(int)number(11,1,MAX_ROWS);persist=flag(12);
        rounding=get(13).toLowerCase(Locale.ROOT);
        Formula expression;
        try{expression=new Formula(get(14));}catch(RuntimeException e){warn("主公式已回退到原包默认值",e);expression=new Formula(Formula.DEFAULT);}
        formula=expression;
        journalStart=flag(15);journalGrace=flag(16);grace=(int)number(17,0,Integer.MAX_VALUE);
        whitelist=flag(18);byHunger=flag(19);byTime=!byHunger&&flag(20);offline=flag(21);
        CompoundNBT data=cfg.func_74775_l("groups");
        for(String id:new TreeSet<>(data.func_150296_c())){
            try{
                JsonObject obj=new JsonParser().parse(data.func_74779_i(id)).getAsJsonObject();
                if(!obj.has("enabled")||obj.get("enabled").getAsBoolean())groups.add(new FoodGroup(id,obj,formula));
            }catch(RuntimeException e){warn("已跳过无效食物组 "+id,e);}
        }
    }
    private static String key(int n){String def=DEFAULTS[n];return def.substring(2,def.indexOf('='));}
    private static String fallback(int n){String def=DEFAULTS[n];return def.substring(def.indexOf('=')+1);}
    private String get(int n){String value=packet.func_74779_i(key(n));return value.isEmpty()?fallback(n):value;}
    private boolean flag(int n){return Boolean.parseBoolean(get(n));}
    private double number(int n,double min,double max){
        try{double d=Double.parseDouble(get(n));if(Double.isFinite(d))return Math.max(min,Math.min(max,d));}catch(NumberFormatException ignored){}
        return Double.parseDouble(fallback(n));
    }
    static DietRules load(){
        CompoundNBT cfg=new CompoundNBT(),groups=new CompoundNBT();
        Path dir=FMLPaths.CONFIGDIR.get().resolve("SpiceOfLife");
        Path file=dir.resolveSibling("SpiceOfLife.cfg");
        try{
            Files.createDirectories(dir);
            if(!Files.exists(file)){
                List<String> lines=new ArrayList<>();
                lines.add("# 饮食多样性  ·  修改后重启，或由管理员执行 /spiceoflife reload。");
                lines.add("# 食物组放在同级 SpiceOfLife 目录。保护期按累计餐数，历史默认按餐数计算。");
                lines.add("# 使用饥饿值队列时优先于时间队列。每个玩家最多保留 512 条记录。");
                lines.add("# 公式变量 "+String.join(", ",Formula.VARIABLES));
                lines.add("\" main \" {");lines.add("    "+DEFAULTS[0]);lines.add("}");
                lines.add("client {");lines.add("    "+DEFAULTS[1]);lines.add("}");lines.add("server {");
                for(int i=2;i<DEFAULTS.length;i++)lines.add("    "+DEFAULTS[i]);
                lines.add("}");
                Files.write(file,lines,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
            }
            for(String line:Files.readAllLines(file,StandardCharsets.UTF_8)){
                String s=line.trim();int eq=s.indexOf('=');
                if(eq<3||s.charAt(1)!=':'||s.startsWith("#"))continue;
                String name=s.substring(2,eq).trim(),value=s.substring(eq+1).trim();
                for(int n=0;n<DEFAULTS.length;n++)if(name.equals(key(n))&&value.length()<=2048)cfg.func_74778_a(name,value);
            }
        }catch(IOException e){warn("无法读写配置，将使用缺省值",e);}
        Path example=dir.resolve("example-food-group.json");
        try{
            if(!Files.exists(example))Files.write(example,Arrays.asList("{",
                "  \"name\": \"示例 · 水果与浆果\",",
                "  \"enabled\": false,",
                "  \"food\": {\"oredict\":[\"listAllfruit\",\"listAllberry\"], \"items\":[\"minecraft:apple\",\"minecraft:golden_apple:0\"], \"tags\":[\"forge:fruits\"]},",
                "  \"exclude\": {\"items\":[\"harvestcraft:strawberryItem\"]},",
                "  \"blacklist\": false, \"hidden\": false, \"color\": \"gold\",",
                "  \"formula\": \"MAX(0, 1 - count/2)\"","}"),StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
        }catch(IOException e){warn("未能生成分组示例",e);}
        try(DirectoryStream<Path> files=Files.newDirectoryStream(dir,"*.json")){
            int remaining=512*1024;
            for(Path path:files){
                if(!Files.isRegularFile(path))continue;
                try{
                    String id=path.getFileName().toString();id=id.substring(0,id.length()-5);
                    if(Files.size(path)>60000)throw new IOException("食物组文件过大");
                    JsonObject json=new JsonParser().parse(new String(Files.readAllBytes(path),StandardCharsets.UTF_8)).getAsJsonObject();
                    if(json.has("enabled")&&!json.get("enabled").getAsBoolean())continue;
                    String encoded=json.toString();
                    int size=encoded.getBytes(StandardCharsets.UTF_8).length;
                    if(size>remaining||size>60000)throw new IOException("分组同步数据超出上限");
                    groups.func_74778_a(id,encoded);remaining-=size;
                }catch(RuntimeException|IOException e){warn("食物组读取失败 "+path.getFileName(),e);}
            }
        }catch(IOException e){warn("无法扫描食物组目录",e);}
        cfg.func_218657_a("groups",groups);
        return new DietRules(cfg);
    }
    private static void warn(String text,Throwable error){System.err.println("[SpiceOfLife] "+text+" "+error);}
    List<FoodGroup> groups(Item item){
        if(groups.isEmpty())return Collections.emptyList();
        List<FoodGroup> result=new ArrayList<>();
        for(FoodGroup g:groups)if(g.matches(item))result.add(g);
        return result;
    }
    boolean immune(List<FoodGroup> found){
        if(whitelist&&found.isEmpty())return true;
        for(FoodGroup g:found)if(g.blacklist)return true;
        return false;
    }
    FoodValues modify(FoodValues v,double factor){
        if(!enabled||factor==1)return v;
        int h=v.hunger;float s=v.saturationModifier;
        if(affectHunger&&(h>0||h<0&&negativeHunger)){
            float x=h*(h<0?2-(float)factor:(float)factor);
            h=(int)Math.max(-32767,Math.min(32767,rounding.equals("ceiling")?Math.ceil(x):rounding.equals("floor")?Math.floor(x):Math.round(x)));
        }
        if(affectSat&&(s>0||s<0&&negativeSat))s*=s<0?2-factor:factor;
        return new FoodValues(h,s);
    }
    int duration(int original,double factor){
        if(speed<=0||!enabled)return original;
        float divisor=(float)Math.pow((float)factor,(float)speed);
        int result=divisor>0?Math.max(1,(int)(original/divisor)):Short.MAX_VALUE;
        return maxDuration>0?Math.min(maxDuration,result):result;
    }
}
