import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/** 在构建时转换原包的工具图层。保持原像素网格，只使用整像素位移、直角旋转及材料色阶替换。 */
public final class Atlas {
    static ZipOutputStream atlas;
    static BufferedImage read(ZipFile zip,String name)throws Exception {
        String path="assets/tconstruct/textures/"+name+".png";
        if(zip.getEntry(path)==null) throw new IllegalStateException(path);
        try(InputStream stream=zip.getInputStream(zip.getEntry(path))) {return ImageIO.read(stream);}
    }
    static BufferedImage empty(int size) {return new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);}
    static void save(BufferedImage img,String name)throws Exception {
        ByteArrayOutputStream stream=new ByteArrayOutputStream(1024);
        ImageIO.write(img,"png",stream);
        atlas.putNextEntry(new ZipEntry("assets/jurassic_tconstruct/textures/"+name+".png"));
        stream.writeTo(atlas);
        atlas.closeEntry();
    }
    static int rgb(int r,int g,int b) {return (Math.max(0,Math.min(255,r))<<16)|(Math.max(0,Math.min(255,g))<<8)|Math.max(0,Math.min(255,b));}
    static int value(int argb) {return ((argb>>16&255)*3+(argb>>8&255)*6+(argb&255))/10;}
    static int[] parse(String[] spec) {
        TreeMap<Integer,Integer> stops=new TreeMap<>();
        for(int i=1;i<spec.length;i++) {
            String[] piece=spec[i].split(":");
            stops.put(Integer.valueOf(piece[0]),Integer.parseInt(piece[1],16));
        }
        int[] result=new int[256];
        for(int i=0;i<256;i++) {
            int a=Math.max(stops.firstKey(),Math.min(stops.lastKey(),i));
            int lo=stops.floorKey(a),hi=stops.ceilingKey(a);
            int from=stops.get(lo),to=stops.get(hi);
            for(int shift=0;shift<24;shift+=8) {
                int x=(from>>shift)&255,y=(to>>shift)&255;
                result[i]|=(x+(y-x)*(a-lo)/Math.max(1,hi-lo))<<shift;
            }
        }
        return result;
    }
    static BufferedImage place(BufferedImage src,int dx,int dy,int rotation) {
        int n=src.getWidth();
        if(n!=src.getHeight())throw new IllegalArgumentException("原图尺寸不符");
        BufferedImage out=empty(n);
        int count=0;
        for(int j=0;j<n;j++) for(int i=0;i<n;i++) {
            int argb=src.getRGB(i,j);
            if(argb>>>24==0)continue;
            int x=i+dx,y=j+dy;
            for(int k=0;k<rotation;k+=90) {
                int old=x;
                x=n-1-y;y=old;
            }
            if(x<0||y<0||x>=n||y>=n)throw new IllegalArgumentException("部件位移超出原图");
            out.setRGB(x,y,argb);
            count++;
        }
        if(count==0)throw new IllegalArgumentException("原图为空");
        return out;
    }
    static BufferedImage tint(BufferedImage src,int[] ramp) {
        int n=src.getWidth();
        BufferedImage out=empty(n);
        for(int y=0;y<n;y++)for(int x=0;x<n;x++) {
            int argb=src.getRGB(x,y);
            if(argb>>>24!=0)out.setRGB(x,y,(argb&0xff000000)|ramp[value(argb)]);
        }
        return out;
    }
    static boolean mask(BufferedImage part,int x,int y) {
        return x>=0&&y>=0&&x<part.getWidth()&&y<part.getHeight()&&(part.getRGB(x,y)>>>24)>0;
    }
    static void pattern(BufferedImage part,BufferedImage blank,String name)throws Exception {
        int n=part.getWidth();
        BufferedImage icon=empty(n);
        for(int y=0;y<n;y++)for(int x=0;x<n;x++) {
            // 和同页的官方模具一致，图案以深色轮廓和右下高光表现压痕。
            boolean filled=mask(part,x,y);
            boolean above=mask(part,x,y-1),left=mask(part,x-1,y);
            if(filled && (!above||!left||!mask(part,x,y+1)||!mask(part,x+1,y)))icon.setRGB(x,y,0xcf382b1c);
            else if(filled)icon.setRGB(x,y,0x48291e13);
            else if(above||left)icon.setRGB(x,y,0x80fff4cc);
        }
        save(icon,"gui/tinker_pattern/"+name);
        // 以旧包空白金铸模为底，使用和部件相同的轮廓压出凹槽。
        castPattern(part,blank,name,new String[]{"cast","sand_cast","red_sand_cast","clay_cast"});
    }
    static void stencil(BufferedImage shape,BufferedImage blank,String name)throws Exception {
        int n=shape.getWidth();
        if(blank.getWidth()!=n)throw new IllegalStateException("模具尺寸不符 "+name);
        BufferedImage out=empty(n);
        for(int y=0;y<n;y++)for(int x=0;x<n;x++){
            int color=blank.getRGB(x,y);
            if((color>>>24)!=0&&mask(shape,x,y)){
                int l=(!mask(shape,x,y-1)||!mask(shape,x-1,y))?34:70;
                color=0xff000000|rgb(l,l*3/5,l/4);
            }
            out.setRGB(x,y,color);
        }
        save(out,"item/stencil/"+name);
    }
    static void castPattern(BufferedImage part,BufferedImage blank,String name,String[] molds)throws Exception {
        int n=part.getWidth();
        for(String mold:molds) {
            BufferedImage out=empty(n);
            for(int y=0;y<n;y++)for(int x=0;x<n;x++) {
                int c=blank.getRGB(x,y);
                if(c>>>24==0)continue;
                int l=value(c);
                if(mask(part,x,y))l=(!mask(part,x,y-1)||!mask(part,x-1,y))?59:92;
                else if(mask(part,x,y-1)||mask(part,x-1,y))l=245;
                else if(mold.equals("cast")) {out.setRGB(x,y,c);continue;}
                if(!mold.equals("cast"))l+=((x*31+y*19+x*y*7)%23)-11;
                int shade=mold.equals("cast")?rgb(l*6/5,l,l/3):
                          mold.equals("clay_cast")?rgb(l*167/191,l*116/191,l*152/191):
                          mold.equals("sand_cast")?rgb(l,l*91/100,l*68/100):rgb(l*94/100,l*55/100,l*28/100);
                out.setRGB(x,y,0xff000000|shade);
            }
            save(out,"item/"+mold+"/"+name);
        }
    }
    public static void main(String[] args)throws Exception {
        ImageIO.setUseCache(false);
        Path folder=Paths.get(args[0]);
        // 图层直接写入临时归档，避免 Windows 上生成、回读和清理数千个小文件。
        Map<String,int[]> palettes=new TreeMap<>();
        for(String line:Files.readAllLines(folder.resolve("palette.txt"))) {
            String[] fields=line.split(" ");
            palettes.put(fields[0],parse(fields));
        }
        try(ZipFile old=new ZipFile(args[1]);ZipOutputStream archive=new ZipOutputStream(Files.newOutputStream(folder.resolve("atlas.zip")))) {
            atlas=archive;
            BufferedImage cast=read(old,"items/cast"),wood=read(old,"items/pattern");
            for(String line:Files.readAllLines(folder.resolve("atlas.txt"))) {
                String[] f=line.split(" ");
                try {
                    BufferedImage raw=place(read(old,f[1]),Integer.parseInt(f[3]),Integer.parseInt(f[4]),Integer.parseInt(f[5]));
                    // 旧部件对应的新版项沿用官方工具图层，只单独制作黏土铸模轮廓。
                    if(f[0].equals("clay")){
                        stencil(raw,wood,f[2]);
                        castPattern(raw,cast,f[2],new String[]{"clay_cast"});
                        continue;
                    }
                    save(raw,f[2]);
                    if(f[0].equals("shard"))castPattern(raw,cast,"shard",new String[]{"cast"});
                    if(f[0].equals("part")){
                        String name=f[2].substring(f[2].lastIndexOf('/')+1);
                        pattern(raw,cast,name);
                        stencil(raw,wood,name);
                    }
                    for(Map.Entry<String,int[]> palette:palettes.entrySet()){
                        String key=palette.getKey();
                        String variant=key.equals("jurassic_tconstruct_paper")?"_paper":
                            key.equals("jurassic_tconstruct_cactus")?"_cactus":
                            key.equals("jurassic_tconstruct_obsidian")?"_contrast":
                            key.equals("tconstruct_bone")?"_bone_base":"";
                        BufferedImage shape=raw;
                        if(!variant.isEmpty() && old.getEntry("assets/tconstruct/textures/"+f[1]+variant+".png")!=null) {
                            // 特殊材质会伸出尖刺或纸边，使用原包附带的对应图层。
                            shape=place(read(old,f[1]+variant),Integer.parseInt(f[3]),Integer.parseInt(f[4]),Integer.parseInt(f[5]));
                        }
                        save(tint(shape,palette.getValue()),f[2]+"_"+key);
                    }
                } catch(Exception ex) {throw new IllegalStateException("处理原图失败 "+line,ex);}
            }
        }
    }
}
