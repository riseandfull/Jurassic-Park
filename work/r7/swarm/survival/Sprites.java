import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** 直接读取原包 18 像素网格中的四个状态图标，不改变像素。 */
public final class Sprites {
    public static void main(String[] args)throws Exception{
        Path folder=Paths.get(args[0]);
        BufferedImage sheet=ImageIO.read(folder.resolve("icons.png").toFile());
        int[][] pos={{2,0},{3,0},{2,1},{1,1}};
        String[] key={"hypothermia","hyperthermia","cold_resistance","heat_resistance"};
        for(int i=0;i<pos.length;i++)ImageIO.write(sheet.getSubimage(18*pos[i][0],18*pos[i][1],18,18),"png",folder.resolve(key[i]+".png").toFile());
    }
}
