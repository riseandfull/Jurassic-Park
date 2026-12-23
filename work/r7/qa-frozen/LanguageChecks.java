package local.test;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.LanguageMap;

import static local.test.Checks.*;

// 核对正在渲染的客户端语言表。解析过程使用当前游戏的 LanguageMap，避免与独立 JSON 校验存在转义差异。
final class LanguageChecks {
    static void scan(File f,Map<String,Set<String>> english,Map<String,Map<String,String>> chinese)throws Exception{
        try(ZipFile zip=new ZipFile(f)){
            Enumeration<? extends ZipEntry> entries=zip.entries();
            while(entries.hasMoreElements()){
                ZipEntry entry=entries.nextElement();
                String loc=entry.getName();
                if(!loc.matches("assets/[^/]+/lang/(en_us|zh_cn)\\.json"))continue;
                String mod=loc.split("/")[1];
                try(InputStream stream=zip.getInputStream(entry)){
                    LanguageMap.func_240593_a_(stream,(k,v)->{
                        if(k.startsWith("_comment"))return;
                        if(loc.endsWith("en_us.json"))english.computeIfAbsent(mod,t->new TreeSet<>()).add(k);
                        else chinese.computeIfAbsent(mod,t->new TreeMap<>()).put(k,v);
                    });
                }catch(Exception err){throw new IOException(f.getName()+" "+loc,err);}
            }
        }
    }
    static void run(Minecraft mc)throws Exception{
        Map<String,Set<String>> english=new TreeMap<>();
        Map<String,Map<String,String>> chinese=new TreeMap<>();
        File[] jars=new File(mc.field_71412_D,"mods").listFiles((dir,n)->n.endsWith(".jar"));
        Arrays.sort(jars);
        for(File jar:jars)scan(jar,english,chinese);
        scan(new File(mc.field_71412_D,"resourcepacks/Jurassic-Fixes-1.16.5.zip"),english,chinese);
        LanguageMap map=LanguageMap.func_74808_a();
        int total=0,failed=0;
        for(Map.Entry<String,Set<String>> row:english.entrySet()){
            String mod=row.getKey();
            Map<String,String> table=chinese.getOrDefault(mod,Collections.emptyMap());
            int count=0;
            for(String key:row.getValue()){
                total++;
                String v=table.get(key),live=map.func_230503_a_(key);
                if(v==null||!map.func_230506_b_(key)||!v.equals(live)){
                    if(failed++<32)System.out.println("JC_QA LANG_DIFFERENCE "+mod+" "+key+" 期望 "+v+" 实际 "+live);
                }else count++;
            }
            System.out.println("JC_QA LANG_COVERAGE "+mod+" "+count+"/"+row.getValue().size());
        }
        System.out.println("JC_QA LANG_TOTAL "+total+" "+english.size()+" 缺失或覆盖 "+failed);
        ok(total>=10992&&english.size()>=62&&failed==0,"语言项与客户端不一致 "+failed+"/"+total);
        ok(I18n.func_135052_a("waila.cookingforblockheads:toast_progress","64").equals("烘烤中（64 %）"),"烤面包机百分比");
        ok(I18n.func_135052_a("material.tconstruct.vine.encyclopedia").contains("75%"),"匠魂藤蔓");
        for(String mode:new String[]{"hard","hardcore","insane"}){
            String desc=I18n.func_135052_a("for.beemode."+mode+".desc");
            ok(desc.contains("%")&&!desc.contains("%%")&&!desc.contains("Format error"),"林业蜂群难度 "+desc);
        }
        ok(stack("pamhc2foodcore:applejellyitem").func_200301_q().getString().equals("苹果酱"),"果酱物品名");
        ok(stack("pamhc2foodextended:aebleskiversitem").func_200301_q().getString().equals("松饼球"),"食物扩展物品名");
    }
}
