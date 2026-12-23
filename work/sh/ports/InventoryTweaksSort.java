package jurassic.ports;
import java.util.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraftforge.items.*;
import static jurassic.ports.InventoryTweaksRules.*;

/** 先在副本中完成归并、规则分配和槽位限制检查，再把变化写回原容器。 */
final class InventoryTweaksSort{
    static final class Region{
        final List<Slot> slots=new ArrayList<>();
        int width=9;
        final boolean player;
        Region(boolean player){this.player=player;}
        int index(Slot s){return slots.indexOf(s);}
    }
    static Region player(PlayerInventory inv){
        Region r=new Region(true);
        for(int n=0;n<36;n++)r.slots.add(new Slot(inv,(n+9)%36,0,0));
        return r;
    }
    static Object backing(Slot slot){
        return slot instanceof SlotItemHandler?((SlotItemHandler)slot).getItemHandler():slot.field_75224_c;
    }
    static boolean allowed(Slot s){
        if(s.field_75224_c instanceof PlayerInventory||s.field_75224_c instanceof CraftingInventory||s.field_75224_c instanceof CraftResultInventory)return false;
        return s.getClass()==Slot.class||s.getClass()==SlotItemHandler.class;
    }
    static boolean candidate(Container c){
        if(c==null||c instanceof PlayerContainer||c instanceof WorkbenchContainer)return false;
        if(c instanceof ChestContainer||c instanceof ShulkerBoxContainer||c instanceof HopperContainer||c instanceof DispenserContainer)return true;
        String id=c.getClass().getName().toLowerCase(Locale.ROOT);
        return id.contains("chest")||id.contains("storage")||id.contains("backpack")||id.contains("barrel")||id.contains("crate")||id.contains("shulker")||id.contains("satchel")||id.contains("strongbox")||id.contains("drawer")||id.contains("cabinet");
    }
    static Region chest(Container c,PlayerEntity p){
        if(!candidate(c))return null;
        Region reg=new Region(false);
        Object top=null;Set<Integer> indices=new HashSet<>(),columns=new HashSet<>();
        for(Slot slot:c.field_75151_b){
            if(slot.field_75224_c instanceof PlayerInventory)continue;
            if(!allowed(slot)||!slot.func_82869_a(p))return null;
            Object owner=backing(slot);
            if(top==null)top=owner;
            if(owner!=top||!indices.add(slot.getSlotIndex())||slot.getSlotIndex()<0)return null;
            if(slot.field_75223_e>=0&&slot.field_75223_e<1024)columns.add(slot.field_75223_e);
            reg.slots.add(slot);
        }
        int n=reg.slots.size();
        if(top==null||n<2||n>500000)return null;
        if(top instanceof IInventory){
            IInventory inv=(IInventory)top;
            if(!inv.func_70300_a(p)||n!=inv.func_70302_i_())return null;
        }else if(!(top instanceof IItemHandlerModifiable)||n!=((IItemHandlerModifiable)top).getSlots())return null;
        for(int i=0;i<n;i++)if(!indices.contains(i))return null;
        reg.width=columns.isEmpty()?9:columns.size();
        if(c instanceof ChestContainer||c instanceof ShulkerBoxContainer||c.getClass().getName().contains("ColossalChest"))reg.width=9;
        return reg;
    }
    static boolean sort(Region region,int mode,InventoryTweaksRules cfg,int which){
        if(region==null||mode<0||mode>2)return false;
        final int n=region.slots.size();
        Profile rules=region.player?cfg.profile(which):null;
        ItemStack empty=ItemStack.field_190927_a;
        ItemStack[] saved=new ItemStack[n],result=new ItemStack[n];
        boolean[] fixed=new boolean[n];
        List<ItemStack> packed=new ArrayList<>();
        Map<Item,Map<Integer,List<ItemStack>>> partial=new HashMap<>();
        for(int i=0;i<n;i++){
            Slot slot=region.slots.get(i);ItemStack s=slot.func_75211_c();
            saved[i]=s.func_77946_l();result[i]=empty;
            if(rules!=null&&rules.locked[i]>0){
                fixed[i]=true;result[i]=saved[i];continue;
            }
            if(s.func_190926_b())continue;
            int limit=Math.min(s.func_77976_d(),slot.func_178170_b(s));
            if(s.func_190916_E()>limit||!slot.func_75214_a(s))return false;
            ItemStack rest=s.func_77946_l();
            if(s.func_77985_e()){
                int hash=Objects.hashCode(rest.func_77978_p());
                List<ItemStack> group=partial.computeIfAbsent(s.func_77973_b(),k->new HashMap<>()).computeIfAbsent(hash,k->new ArrayList<>());
                Iterator<ItemStack> it=group.iterator();
                while(it.hasNext()&&!rest.func_190926_b()){
                    ItemStack prior=it.next();if(!ItemHandlerHelper.canItemStacksStack(prior,rest))continue;
                    int amount=Math.min(rest.func_190916_E(),limit-prior.func_190916_E());
                    if(amount>0){prior.func_190917_f(amount);rest.func_190918_g(amount);}
                    if(prior.func_190916_E()>=limit)it.remove();
                }
                if(!rest.func_190926_b()&&rest.func_190916_E()<limit)group.add(rest);
            }
            if(!rest.func_190926_b())packed.add(rest);
        }
        Map<ItemStack,Kind> types=new IdentityHashMap<>();
        Map<Item,Kind> plain=new HashMap<>();
        java.util.function.Function<ItemStack,Kind> classify=s->types.computeIfAbsent(s,x->x.func_77942_o()?cfg.classify(x):plain.computeIfAbsent(x.func_77973_b(),i->cfg.classify(x)));
        Comparator<ItemStack> id=Comparator.comparing(s->String.valueOf(s.func_77973_b().getRegistryName()));
        Comparator<ItemStack> order=mode==2?id:Comparator.comparingInt((ItemStack s)->classify.apply(s).rank).thenComparing(id);
        final int sign=cfg.flag("invertToolDamageSorting",true)?-1:1;
        Comparator<ItemStack> compare=order.thenComparingInt(s->sign*s.func_77952_i()).thenComparingInt(s->-s.func_190916_E());
        packed.sort(compare);
        if(rules!=null){
            boolean[] assigned=new boolean[n];
            for(Rule rule:rules.rules){
                for(int pos:rule.targets){
                    if(assigned[pos]||rules.locked[pos]>rule.priority)continue;
                    if(fixed[pos]&&!result[pos].func_190926_b()&&cfg.matches(result[pos],classify.apply(result[pos]),rule.keyword)){assigned[pos]=true;continue;}
                    int index=-1;
                    for(int i=0;i<packed.size();i++)if(cfg.matches(packed.get(i),classify.apply(packed.get(i)),rule.keyword)){index=i;break;}
                    if(index<0)break;
                    ItemStack original=result[pos];result[pos]=packed.remove(index);fixed[pos]=assigned[pos]=true;
                    if(!original.func_190926_b()){packed.add(original);packed.sort(compare);}
                }
            }
        }
        int next=0,width=Math.max(1,region.width),height=(n+width-1)/width;
        for(int k=0;k<width*height&&next<packed.size();k++){
            int index=mode==1?k/height+width*(k%height):k;
            if(index<n&&!fixed[index])result[index]=packed.get(next++);
        }
        if(next!=packed.size())return false;
        for(int i=0;i<n;i++){
            Slot slot=region.slots.get(i);ItemStack s=result[i];
            if(!s.func_190926_b()&&(!slot.func_75214_a(s)||s.func_190916_E()>Math.min(s.func_77976_d(),slot.func_178170_b(s))))return false;
            if(!ItemStack.func_77989_b(slot.func_75211_c(),saved[i]))return false;
        }
        try{
            for(int i=0;i<n;i++)if(!ItemStack.func_77989_b(result[i],saved[i]))region.slots.get(i).func_75215_d(result[i]);
            for(int i=0;i<n;i++)if(!ItemStack.func_77989_b(region.slots.get(i).func_75211_c(),result[i]))throw new IllegalStateException("容器限制改变");
        }catch(RuntimeException err){
            for(int i=0;i<n;i++)if(!ItemStack.func_77989_b(region.slots.get(i).func_75211_c(),saved[i]))region.slots.get(i).func_75215_d(saved[i]);
            LOG.warning("已回退本次整理。"+err);return false;
        }
        return true;
    }
    // 区域编号 0 为箱子，1 为背包，2 为快捷栏。只接受当前菜单可用的普通存储格。
    static int section(Slot s,PlayerEntity p,Region box){
        if(s.field_75224_c==p.field_71071_by){
            int n=s.getSlotIndex();return n<0||n>=36?-1:n<9?2:1;
        }
        return box!=null&&box.index(s)>=0?0:-1;
    }
    static final int STACK=0,ONE=1,ALL=2,EVERY=3,UP=4,DOWN=8,DROP=16,EMPTY=32;
    static boolean move(Container c,PlayerEntity p,int selected,int flags){
        if(selected<0||selected>=c.field_75151_b.size()||flags<0||flags>=64)return false;
        Slot start=c.func_75139_a(selected);
        if(!start.func_75216_d()||!start.func_82869_a(p)||!p.field_71071_by.func_70445_o().func_190926_b())return false;
        Region box=chest(c,p);
        if(c!=p.field_71069_bz&&box==null)return false;
        int from=section(start,p,box);if(from<0)return false;
        int type=flags&3,low=box==null?1:0;
        int to=(flags&UP)!=0?from==low?2:from-1:(flags&DOWN)!=0?from==2?low:from+1:from==0?1:box!=null?0:from==1?2:1;
        ItemStack match=start.func_75211_c().func_77946_l();
        List<Slot> sources=new ArrayList<>(),dest=new ArrayList<>();
        boolean drop=(flags&DROP)!=0,empty=(flags&EMPTY)!=0;
        if(from==0)sources.addAll(box.slots);
        if(to==0)dest.addAll(box.slots);
        for(Slot s:c.field_75151_b){
            if(s.field_75224_c!=p.field_71071_by||s.getSlotIndex()>=36||s.getSlotIndex()<0)continue;
            int section=s.getSlotIndex()<9?2:1;
            if(section==from||from>0&&to==0&&(flags&(UP|DOWN))==0)sources.add(s);
            if(section==to||from==0&&(flags&(UP|DOWN))==0)dest.add(s);
        }
        if(type==ONE||type==STACK)sources=Collections.singletonList(start);
        boolean changed=false;
        for(Slot slot:sources){
            if(!slot.func_75216_d()||!slot.func_82869_a(p))continue;
            ItemStack source=slot.func_75211_c().func_77946_l();
            if(type==ALL&&match.func_77973_b()!=source.func_77973_b())continue;
            if(drop){
                c.func_184996_a(slot.field_75222_d,type==ONE?0:1,ClickType.THROW,p);changed=true;continue;
            }
            int left=type==ONE?1:source.func_190916_E();
            for(int pass=empty?1:0;pass<2&&left>0;pass++)for(Slot target:dest){
                if(left<=0)break;
                if(target==slot||!target.func_75214_a(source))continue;
                ItemStack current=target.func_75211_c();
                if(pass==0?(current.func_190926_b()||!ItemHandlerHelper.canItemStacksStack(current,source)):!current.func_190926_b())continue;
                int take=Math.min(left,Math.min(target.func_178170_b(source),source.func_77976_d())-current.func_190916_E());
                if(take<=0)continue;
                ItemStack part=slot.func_75209_a(take);
                if(part.func_190926_b())break;
                ItemStack next=part.func_77946_l();next.func_190917_f(current.func_190916_E());
                target.func_75215_d(next);slot.func_190901_a(p,part);
                changed=true;left-=part.func_190916_E();
            }
        }
        return changed;
    }
    static void equip(PlayerEntity p,Profile profile){
        PlayerInventory inv=p.field_71071_by;
        for(int k=0;k<36;k++){
            int index=(k+9)%36;if(profile.locked[k]>0)continue;
            ItemStack stack=inv.func_70301_a(index);
            if(!(stack.func_77973_b() instanceof ArmorItem))continue;
            ArmorItem armor=(ArmorItem)stack.func_77973_b();
            int number=36+armor.func_185083_B_().func_188454_b();
            ItemStack current=inv.func_70301_a(number);
            if(!current.func_190926_b()&&(!(current.func_77973_b() instanceof ArmorItem)||
                net.minecraft.enchantment.EnchantmentHelper.func_190938_b(current)||
                ((ArmorItem)current.func_77973_b()).func_200881_e()>=armor.func_200881_e()))continue;
            if(net.minecraft.enchantment.EnchantmentHelper.func_190938_b(stack))continue;
            inv.func_70299_a(number,stack);inv.func_70299_a(index,current);
        }
    }
}

