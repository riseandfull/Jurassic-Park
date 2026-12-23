package local.heritage;

import static local.heritage.TotemicMusic.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;

/** 与旧 LexiconData 的六类条目对应。正文用中文说明新版实际玩法，图示直接读取本世界的配方和仪式参数。 */
abstract class TotemicBook extends Screen {
    static final ResourceLocation BOOK=new ResourceLocation("totemic:textures/gui/totempedia.png");
    static final ResourceLocation GRID=new ResourceLocation("totemic:textures/gui/crafting_overlay.png");
    static final String[] sections={"基础知识","图腾","乐器","仪式","工具","营地"};
    static final String[] sectionIcons={"cedar_sapling","totem_horse","flute","totem_drum","whittling_knife","tipi"};
    static final String[] instruments={"totem_drum","flute","rattle","totem_chime","jingle_dress"};

    static final class Entry {
        final int section;
        final String title,icon;
        final String[] leaves;
        Entry(int s,String title,String icon,String... leaves){
            this.section=s;this.title=title;this.icon=icon;this.leaves=leaves;
        }
    }
    // 页首 + 后接真实合成 ID，@ 后接仪式在运行表中的索引。第 11 篇沿用原本地版的生长圆舞曲。
    static final Entry[] PAGES={
        new Entry(-1,"图腾百科全书","totempedia",""),
        new Entry(1,"雕刻图腾","whittling_knife",
            "先竖放几根原木。握着图腾刻刀，潜行滚轮或右击切换模式。选好基座，松开潜行，右击最下面的原木。",
            "在基座上方连续雕刻一至五段图腾。用不同木材和动物组合效果。五段齐全，范围额外扩大两格。","+whittling_knife"),
        new Entry(1,"图腾的庇护","totem_horse",
            "马加快脚步，鱿鱼维持水下呼吸。烈焰人使你抗火，还有机会治疗着火者。豹猫阻断靠近的苦力怕引信。",
            "蝙蝠免除摔伤，空中潜行可滑翔。蜘蛛能爬墙，潜行时可悬停。牛的抗性让你更耐打，也会拖慢脚步。"),
        new Entry(0,"野牛","buffalo_teeth",
            "用曼丹野牛舞转化牛或哞菇。野牛成年后还会长大，十分钟内生命上限从 15 升至 35。养大后皮肉更多，夜里小心骷髅。"),
        new Entry(2,"演奏与合作","totem_drum",
            "鼓、长笛、摇铃、风铃和叮当舞装都能贡献乐力。各有上限，反复使用会降低效率。看到烟雾就换一种乐器。"),
        new Entry(4,"图腾权杖","totemic_staff",
            "右击图腾查看状态，左击基座取消仪式。平时演奏可加强图腾，乐力每 47 刻衰减一点。","+totemic_staff"),
        new Entry(2,"风铃","totem_chime",
            "风铃挂在实心方块或树叶下，下面要留出一格空气。拆掉上方支撑或堵住下方，风铃会掉落。",
            "潜行轻触风铃可选起始音。风吹过时它能带动相邻风铃，摇响十二秒。在树叶下，风中的乐力有额外加成。","+totem_chime"),
        new Entry(3,"战舞","totem_drum",
            "在八格内集结同伴。成功后获得力量 II，持续三分钟，并得到一分半的速度 II。","@0"),
        new Entry(3,"曼丹野牛舞","buffalo_hide",
            "将牛或哞菇引到基座八格内。每次至多转化两头。原有名字、幼年阶段和生命比例会保留。","@1"),
        new Entry(3,"长笛灌注","flute_infused",
            "把普通长笛放在离基座五格以内的地面，或让附近玩家随身携带长笛。仪式成功时所有这些长笛都会得到灌注。",
            "灌注长笛能提供额外乐力。松开潜行再吹奏，还能吸引身边的动物和村民。","@2"),
        new Entry(3,"祈雨舞","rattle",
            "带上摇铃和长笛。完成仪式后主世界迎来降雨，寒冷地区会下雪。放晴时可以改用干旱仪式。","@3"),
        new Entry(3,"生长圆舞曲","cedar_sapling",
            "催生基座六格内的作物和树苗，持续 45 秒。普通树苗有机会转为红柏，落在附近的鸡蛋也可能孵化。","@5"),
        new Entry(0,"红柏","cedar_log",
            "先借生长圆舞曲取得红柏树苗，再留出向上生长的空间。原木可制三块木板，或用剥皮器加工后制五块。"),
        new Entry(3,"召唤 Baykok","baykok_bow",
            "在基座旁清出一片空地。乐力充足后，四秒内将出现手持灵弓的 Baykok。和平模式无法召唤。",
            "小心它射出的隐形箭，命中后脚步会变慢。带上盾牌和食物，召唤前先让同伴做好准备。","@6"),
        new Entry(5,"圆锥帐篷","tipi",
            "在泥土或草方块上搭建。先留出五格见方、六格高的空间。入口朝向搭建者。右击休息，拆下支架可收回整顶帐篷。",
            "+tipi_wool","+tipi"),
        new Entry(3,"干旱","flute",
            "潜行时先吹笛再摇铃。与祈雨舞的顺序相反，完成后停止降雨。","@4"),
        new Entry(2,"图腾鼓","totem_drum",
            "将鼓放在基座五格以内，左击或右击敲响。两次敲击间隔约一秒。每次提供 7 点乐力，单次仪式最多 80 点。","+totem_drum"),
        new Entry(2,"长笛","flute",
            "手持长笛右击吹奏。约一秒可吹一次。普通长笛提供 5 点乐力，长笛一项的上限为 70 点。",
            "普通长笛也能选定仪式。比如潜行吹两次，可开始长笛灌注。松开潜行后换用鼓等乐器补足乐力。","+flute"),
        new Entry(2,"仪式摇铃","rattle",
            "用野牛牙、原木和木棍合成。手持摇铃右击或挥动就能演奏。每次提供 6 点乐力，上限 90 点。",
            "在准备祈雨舞时，先摇铃后吹笛。还没取得野牛牙时，可先用鼓和风铃进行曼丹野牛舞。","+rattle"),
        new Entry(2,"叮当舞装","jingle_dress",
            "穿在腿部，走动时会给附近仪式提供乐力。铁铃由铁粒制成。舞装可用野牛皮修补。",
            "平常每移动三秒可演奏一次，速度效果下只需两秒。每次提供 6 点乐力，上限 100 点。舞装不参与起始音。",
            "+jingle_dress","+iron_bells"),
        new Entry(3,"如何举行仪式","totemic_staff",
            "选择空地，在一根原木上雕出基座。举行仪式不要求在上方再立动物图腾。把乐器和同伴安排在五格内。",
            "潜行奏出两个起始音。先后顺序很重要。仪式名称和两条进度会出现在屏幕上。松开潜行后开始蓄乐。",
            "上条是已收集的乐力，下条是已用时间。开始阶段超时会失败。难度越高，留给你的时间越短。",
            "让同伴分持不同乐器。每种都有贡献上限，同一种反复演奏时，单次收益也会下降。冒烟就换乐器。",
            "权杖可以查看进度或取消仪式。仪式完成后有些效果会持续生效一段时间。可从模组设置调整进度条位置。"),
        new Entry(4,"剥皮器","bark_stripper",
            "将剥皮器对准红柏原木，连续右击五次。最后一次处理后，原木变为去皮红柏原木。",
            "普通红柏原木适合直接取材。想获得更多木板时，先剥皮，再将原木放进合成栏。","+bark_stripper"),
        new Entry(4,"Baykok 的弓","baykok_bow",
            "击败 Baykok 可以获得灵弓。使用普通箭时，只有射手能看见飞行中的箭。特殊箭保留原有用途。")
    };

    // 每项书签指向一篇的具体页。跟旧版一样，书签跟随这次客户端会话，不写进世界。
    static final Map<Integer,Integer> bookmarks=new LinkedHashMap<>();
    final Deque<int[]> history=new ArrayDeque<>();
    int page,leaf,x,y;
    ItemStack tooltip=ItemStack.field_190927_a;
    String hint;
    int link,mouseX,mouseY;
    TotemicBook(){super(new StringTextComponent("图腾百科全书"));}
    @Override protected void func_231160_c_(){x=(field_230708_k_-146)/2;y=(field_230709_l_-180)/2;}
    @Override public boolean func_231177_au__(){return false;}
    static ItemStack item(String key){return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("totemic",key)));}
    static int sectionPage(int p){return -PAGES[p].section-1;}
    static final int[][] contents={{12,3},{1,2},{4,6,16,17,18,19},{20,10,15,7,8,11,9,13},{5,21,22},{14}};
    static int[] contents(int section){return contents[section];}
    static int bookmarkAt(int i){
        int n=0;
        for(int key:bookmarks.keySet())if(i==n++)return key;
        return 0;
    }
    void select(int p,int l){
        if(p<-sections.length||p>=PAGES.length)return;
        if(l<0||p<=0&&l!=0||p>0&&l>=PAGES[p].leaves.length)return;
        page=p;leaf=l;link=0;
    }
    void jump(int p,int l){
        if(page==p&&leaf==l)return;
        history.addFirst(new int[]{page,leaf});
        if(history.size()>64)history.removeLast();
        select(p,l);
    }
    void back(){
        int[] prior=history.pollFirst();
        if(prior!=null)select(prior[0],prior[1]);
        else select(page>0?sectionPage(page):0,0);
    }
    void turn(int n){select(Math.max(0,Math.min(PAGES.length-1,page+n)),0);}
    void move(int dir){
        if(page==0){select(dir>0?-1:-sections.length,0);return;}
        if(page<0){select(-1-Math.floorMod(-1-page+dir,sections.length),0);return;}
        int l=leaf+dir;
        if(l>=0&&l<PAGES[page].leaves.length){select(page,l);return;}
        int[] pages=contents(PAGES[page].section);
        for(int i=0;i<pages.length;i++)if(pages[i]==page){
            int j=i+dir;
            if(j<0||j>=pages.length){select(sectionPage(page),0);return;}
            int next=pages[j];
            select(next,dir>0?0:PAGES[next].leaves.length-1);return;
        }
    }
    void bookmark(int slot,boolean remove){
        if(slot<0||slot>=10)return;
        int target=bookmarkAt(slot);
        if(target>0){
            if(remove)bookmarks.remove(target);else jump(target,bookmarks.get(target));
        }else if(slot==bookmarks.size()&&page>0&&!remove)bookmarks.putIfAbsent(page,leaf);
    }
    static boolean inside(int a,int b,int width,int height,double mx,double my){return mx>=a&&my>=b&&mx<a+width&&my<b+height;}
    @Override public boolean func_231043_a_(double x,double y,double d){if(d!=0)move(d>0?-1:1);return true;}
    @Override public boolean func_231046_a_(int key,int scan,int mods){
        if(key==262||key==263){move(key==262?1:-1);return true;}
        if(key==259){back();return true;}
        if(key==268){jump(0,0);return true;}
        return super.func_231046_a_(key,scan,mods);
    }
    @Override public boolean func_231044_a_(double mx,double my,int b){
        int u=(int)Math.floor(mx-x),v=(int)Math.floor(my-y);
        if(b==1){back();return true;}
        if(b!=0)return false;
        if(inside(-65,12,65,126,u,v)){jump(-1-(v-12)/21,0);return true;}
        if(inside(146,12,67,150,u,v)){bookmark((v-12)/15,func_231173_s_());return true;}
        if(inside(13,146,120,19,u,v)){
            if(u<42)move(-1);else if(u>=104)move(1);else jump(0,0);
            return true;
        }
        if(page==0&&inside(16,30,114,114,u,v)){jump(-1-(v-30)/19,0);return true;}
        if(page<0&&inside(16,29,114,112,u,v)){
            int[] pages=contents(-page-1);int j=(v-29)/14;
            if(j<pages.length)jump(pages[j],0);
            return true;
        }
        if(page>0&&inside(15,12,116,133,u,v)){
            if(link>0&&inside(mouseX-2,mouseY-2,5,5,mx,my))jump(link,0);
            else move(u<73?-1:1);
            return true;
        }
        return false;
    }
    static final int BROWN=0x533620,RED=0x792e21,GREEN=0x365f43;
    boolean hover(int a,int b,int width,int height){return inside(a,b,width,height,mouseX-x,mouseY-y);}
    void label(MatrixStack m,String text,int u,int v,int color){field_230712_o_.func_238421_b_(m,text,x+u,y+v,color);}
    void center(MatrixStack m,String text,int v,int color){label(m,text,73-field_230712_o_.func_78256_a(text)/2,v,color);}
    void rect(MatrixStack m,int left,int top,int w,int h,int color){func_238467_a_(m,x+left,y+top,x+left+w,y+top+h,color);}
    int rowEnd(String remaining){
        int cut=Math.max(1,field_230712_o_.func_238412_a_(remaining,110).length());
        if(cut<remaining.length()){
            if("。，、！；）".indexOf(remaining.charAt(cut))>=0&&cut>1)cut--;
            while(cut>1&&Character.isDigit(remaining.charAt(cut-1))&&Character.isDigit(remaining.charAt(cut)))cut--;
        }
        return cut;
    }
    java.util.List<String> lines(String body){
        java.util.List<String> out=new ArrayList<>();
        while(!body.isEmpty()){
            int end=rowEnd(body);
            out.add(body.substring(0,end));
            body=body.substring(end).trim();
        }
        return out;
    }
    void icon(ItemStack stack,int u,int v,boolean follow){
        if(stack.func_190926_b())return;
        field_230707_j_.func_180450_b(stack,x+u,y+v);
        if(stack.func_190916_E()>1)field_230707_j_.func_180453_a(field_230712_o_,stack,x+u,y+v,null);
        if(!hover(u,v,16,16))return;
        tooltip=stack;
        if(follow)for(int i=1;i<PAGES.length;i++)if(stack.func_77973_b()==item(PAGES[i].icon).func_77973_b()){
            if(i!=page)link=i;
            return;
        }
    }
    void ribbons(MatrixStack m){
        int group=page<0?-1-page:PAGES[page].section;
        for(int i=0;i<sections.length;i++){
            int v=12+21*i;
            boolean hot=hover(-65,v,65,20);
            rect(m,-65,v,65,19,hot?0xff976135:i==group?0xff385745:0xff572f20);
            rect(m,-65,v,3,19,hot||i==group?0xffe9b165:0xff915a3d);
            label(m,sections[i],-34-field_230712_o_.func_78256_a(sections[i])/2,v+5,0xfff7d0);
        }
        boolean add=page>0&&!bookmarks.containsKey(page)&&bookmarks.size()<10;
        for(int i=0;i<bookmarks.size()+(add?1:0);i++){
            int id=bookmarkAt(i),v=12+i*15;
            boolean hot=hover(146,v,67,15);
            rect(m,146,v,67,14,hot?0xff986836:id==page?0xff35604d:0xff653220);
            String text=id==0?"+ 书签":PAGES[id].title;
            label(m,field_230712_o_.func_238412_a_(text,62),149,v+3,0xffefbb);
            if(hot)hint=id==0?"收藏这一页":text+" · Shift 点击移除";
        }
    }
    void index(MatrixStack m){
        center(m,page==0?"图腾百科全书":sections[-1-page],14,RED);
        if(page==0)for(int i=0;i<sections.length;i++){
            int v=30+i*19;
            if(hover(16,v,114,19))rect(m,15,v,116,18,0x33659a52);
            icon(item(sectionIcons[i]),19,v+1,false);
            label(m,sections[i],41,v+5,BROWN);
            label(m,Integer.toString(contents(i).length),116,v+5,GREEN);
        }else{
            int[] ids=contents(-1-page);
            for(int i=0;i<ids.length;i++){
                int v=29+i*14;
                if(hover(16,v,114,14))rect(m,15,v,116,14,0x33659a52);
                label(m,String.valueOf(i+1),18,v+3,GREEN);
                label(m,PAGES[ids[i]].title,31,v+3,BROWN);
            }
        }
    }
    IRecipe<?> recipe(String key){
        return field_230706_i_.field_71441_e.func_199532_z().func_215367_a(new ResourceLocation("totemic",key)).orElse(null);
    }
    void crafting(MatrixStack m,String key){
        IRecipe<?> rec=recipe(key);
        if(rec==null){center(m,"本世界未提供此配方",80,RED);return;}
        RenderSystem.color4f(1,1,1,1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        field_230706_i_.func_110434_K().func_110577_a(GRID);
        func_238474_b_(m,x,y,0,0,146,144);
        icon(rec.func_77571_b(),65,17,false);
        int tick=(int)(field_230706_i_.field_71441_e.func_82737_E()/30);
        java.util.List<Ingredient> ingredients=rec.func_192400_c();
        for(int i=0;i<Math.min(9,ingredients.size());i++){
            ItemStack[] choices=ingredients.get(i).func_193365_a();
            if(choices.length>0)icon(choices[Math.floorMod(tick,choices.length)],36+i%3*29,53+i/3*29,true);
        }
        String name=rec.func_77571_b().func_200301_q().getString();
        if("tipi_wool".equals(key))name="羊毛帐篷";
        if("tipi".equals(key))name="野牛皮帐篷";
        center(m,field_230712_o_.func_238412_a_(name,110),136,RED);
    }
    static ItemStack[] notes(int rite){
        return new ItemStack[]{item(instruments[CODE[rite]/10]),item(instruments[CODE[rite]%10])};
    }
    int duration(int rite){
        net.minecraft.world.Difficulty d=field_230706_i_.field_71441_e.func_175659_aa();
        return TotemicMusic.limit(rite,d);
    }
    void ceremony(MatrixStack m,int rite){
        center(m,RITES[rite],14,RED);
        center(m,"潜行演奏起始音",32,BROWN);
        ItemStack[] notes=notes(rite);
        for(int i=0;i<2;i++){
            int u=43+44*i;rect(m,u-3,46,22,22,0x305e391e);
            icon(notes[i],u,49,true);
        }
        center(m,"→",53,GREEN);
        center(m,"松开潜行继续演奏",79,BROWN);
        center(m,"所需乐力  "+NEED[rite],97,GREEN);
        center(m,"限时  "+String.format(Locale.ROOT,"%.1f",duration(rite)/20f)+" 秒",112,RED);
        center(m,"时限随难度变化",130,BROWN);
    }
    @Override public void func_230430_a_(MatrixStack m,int mx,int my,float partial){
        func_230446_a_(m);
        mouseX=mx;mouseY=my;hint=null;tooltip=ItemStack.field_190927_a;link=0;
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.color4f(1,1,1,1);
        field_230706_i_.func_110434_K().func_110577_a(BOOK);
        func_238474_b_(m,x,y,0,0,146,180);
        ribbons(m);
        String mid="目录";
        if(page<=0)index(m);
        else{
            Entry data=PAGES[page];
            String text=data.leaves[leaf];
            if(text.startsWith("+"))crafting(m,text.substring(1));
            else if(text.startsWith("@"))ceremony(m,Integer.parseInt(text.substring(1)));
            else{
                center(m,data.title,14,RED);
                icon(item(data.icon),65,27,false);
                int line=49;
                for(String row:lines(text)){label(m,row,18,line,BROWN);line+=11;}
            }
            mid="目录  "+(leaf+1)+"/"+data.leaves.length;
        }
        center(m,mid,151,hover(42,146,62,19)?GREEN:RED);
        label(m,"◀",18,151,GREEN);label(m,"▶",117,151,GREEN);
        center(m,"滚轮翻页    右键返回",184,0xffefc7);
        if(!tooltip.func_190926_b())func_230457_a_(m,tooltip,mx,my);
        else if(hint!=null)func_238652_a_(m,new StringTextComponent(hint),mx,my);
    }
}
