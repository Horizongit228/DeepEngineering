import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.Random;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

// Original procedural 16x16 pixel art. No external textures or dependencies.
class TextureGenerator {
    static Path root;
    static BufferedImage vanillaStone, vanillaDeep;
    static final String[] METALS = {"tin","lead","silver","tungsten"};
    static final int[] COLORS = {0x9dc6bf,0x69718d,0xc0e5f1,0x8e876f};
    static int shade(int rgb,int n) {
        return (clamp(((rgb>>16)&255)+n)<<16)|(clamp(((rgb>>8)&255)+n)<<8)|clamp((rgb&255)+n);
    }
    static int clamp(int x){return Math.max(0,Math.min(255,x));}
    static void px(BufferedImage b,int x,int y,int c){if(x>=0&&x<16&&y>=0&&y<16)b.setRGB(x,y,0xff000000|c);}
    static void rect(BufferedImage b,int x,int y,int w,int h,int c){for(int i=x;i<x+w;i++)for(int j=y;j<y+h;j++)px(b,i,j,c);}
    static BufferedImage image(){return new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);}
    static BufferedImage noise(int c,String seed){
        var b=image();var r=new Random(seed.hashCode());
        for(int x=0;x<16;x++)for(int y=0;y<16;y++)px(b,x,y,shade(c,r.nextInt(29)-14));
        return b;
    }
    static void save(BufferedImage b,String path)throws Exception{
        var p=root.resolve(path+".png");Files.createDirectories(p.getParent());ImageIO.write(b,"PNG",p.toFile());
    }
    static BufferedImage vanilla(ZipFile jar,String name)throws Exception{
        var entry=jar.getEntry("assets/minecraft/textures/block/"+name+".png");
        if(entry==null)throw new IllegalStateException("Missing vanilla texture "+name);
        try(var stream=jar.getInputStream(entry)){return ImageIO.read(stream);}
    }
    static BufferedImage ore(String n,int c,boolean deep){
        var b=image();var base=deep?vanillaDeep:vanillaStone;
        for(int x=0;x<16;x++)for(int y=0;y<16;y++)b.setRGB(x,y,base.getRGB(x,y));
        int[][] veins={{3,3},{10,2},{6,8},{13,11},{2,12},{10,6}};
        var rng=new Random(n.hashCode()+(deep?73:0));
        for(int[] p:veins){
            int x=p[0],y=p[1];int[][] shape={{0,0},{1,0},{1,-1},{2,0}};
            for(int i=0;i<shape.length;i++){
                int xx=x+shape[i][0],yy=y+shape[i][1],bg=base.getRGB(xx,yy);
                int tone=shade(c,i==2?10:i==0?-35:-12);
                int mix=deep?46:57;
                int r=(((bg>>16)&255)*(100-mix)+((tone>>16)&255)*mix)/100;
                int g=(((bg>>8)&255)*(100-mix)+((tone>>8)&255)*mix)/100;
                int bl=((bg&255)*(100-mix)+(tone&255)*mix)/100;
                px(b,xx,yy,(r<<16)|(g<<8)|bl);
            }
        }return b;
    }
    static BufferedImage ingot(int c){
        var b=image();rect(b,2,8,12,5,shade(c,-55));rect(b,3,6,10,6,c);
        rect(b,4,5,8,2,shade(c,40));rect(b,4,7,8,1,shade(c,15));rect(b,3,11,10,1,shade(c,-25));
        px(b,2,10,shade(c,-20));px(b,13,9,shade(c,-30));return b;
    }
    static BufferedImage chunks(int c,boolean crushed){
        var b=image();int[][] p=crushed?new int[][]{{3,10},{7,12},{11,10},{5,6},{10,5},{12,13}}:new int[][]{{3,8},{8,4},{9,10}};
        int w=crushed?3:5;
        for(var q:p){rect(b,q[0],q[1],w,w-1,shade(c,-45));rect(b,q[0]+1,q[1]-1,w-1,w-1,c);px(b,q[0]+1,q[1]-1,shade(c,45));}
        return b;
    }
    static BufferedImage panel(int c){
        var b=noise(c,"panel"+c);
        rect(b,0,0,16,1,shade(c,35));rect(b,0,0,1,16,shade(c,25));rect(b,0,15,16,1,shade(c,-45));rect(b,15,0,1,16,shade(c,-45));
        for(int x:new int[]{2,13})for(int y:new int[]{2,13}){px(b,x,y,0x24272b);px(b,x,y-1,0xd4d7da);}
        return b;
    }
    static BufferedImage gear(){
        var b=image();int c=0xc48e45;
        rect(b,4,4,8,8,shade(c,-35));rect(b,6,1,4,14,c);rect(b,1,6,14,4,c);rect(b,3,3,10,10,c);
        for(int[] q:new int[][]{{3,3},{11,3},{3,11},{11,11}})rect(b,q[0],q[1],2,2,shade(c,25));
        rect(b,6,6,4,4,shade(c,-55));rect(b,7,7,2,2,0x293039);return b;
    }
    static BufferedImage head(int c){
        var b=image();for(int y=2;y<12;y++){int w=Math.min(6,(y+1)/2);rect(b,8-w,y,w*2,1,c);px(b,8-w,y,shade(c,40));if(y%3==0)rect(b,8-w,y,w*2,1,shade(c,-36));}
        rect(b,5,12,6,3,0x525a60);rect(b,6,12,2,3,0xb7bfc6);return b;
    }
    static BufferedImage front(String n,boolean on){
        var b=panel(0x515b62);rect(b,2,3,12,10,0x20272d);rect(b,3,4,10,8,0x38434b);
        int accent=n.equals("shaft_sinker")?0xe5a92f:n.equals("advanced_drill")?0x5bbbc5:0xce9b43;
        if(n.equals("shaft_sinker")){
            rect(b,3,4,10,8,0x293139); for(int x=4;x<12;x+=3)rect(b,x,5,2,6,0xe5a92f);
            rect(b,5,10,6,2,0xc0c7ca);
        }else if(n.equals("ore_crusher")){
            for(int y=5;y<12;y+=3){rect(b,4,y,8,2,0x9aadb3);px(b,5,y,0xe4e9e9);px(b,10,y+1,0x56636b);}
        }else{
            for(int y=4;y<12;y++){int w=Math.max(1,(12-y)/2);rect(b,8-w,y,w*2,1,y%2==0?accent:shade(accent,-45));}
        }
        rect(b,12,2,2,2,on?0x67ff91:0x532c29);rect(b,3,13,10,1,accent);return b;
    }
    static BufferedImage top(String n){
        var b=panel(0x626e74);int c=n.equals("advanced_drill")?0x5bbbc5:0xce9b43;
        rect(b,4,4,8,8,0x293139);rect(b,5,5,6,6,c);
        if(!n.equals("ore_crusher")){rect(b,7,2,2,8,shade(c,30));rect(b,5,3,6,2,shade(c,30));}
        return b;
    }
    static BufferedImage explosive(int c,boolean lit,boolean top,int type){
        var b=panel(type<3?0x484c50:shade(c,-25));
        int accent=lit?0xffdd66:c;
        if(top){
            rect(b,3,3,10,10,shade(c,-35));rect(b,4,4,8,8,c);
            rect(b,5,5,6,6,0x282e34);rect(b,6,6,4,4,accent);
            for(int i=0;i<=type%3;i++)px(b,3+i*2,12,0xe4ded2);
        }else if(type==0){
            rect(b,2,3,12,10,c);for(int x=2;x<14;x+=4)for(int y=3;y<6;y++)px(b,x+y-3,y,0x292c2d);
            rect(b,3,8,10,4,0xe9d2a3);rect(b,5,9,6,2,0x343238);
        }else if(type==1){
            rect(b,2,2,12,12,c);rect(b,3,4,10,8,shade(c,-42));
            rect(b,2,3,12,2,0x9ca5ab);rect(b,2,11,12,2,0x9ca5ab);
            rect(b,5,6,6,4,0x272c31);rect(b,6,7,4,2,accent);
        }else if(type==2){
            rect(b,2,2,12,12,0x282e38);rect(b,3,4,10,8,c);
            for(int y=5;y<12;y+=3){rect(b,4,y,8,1,shade(c,60));px(b,5,y+1,0x191d25);}
            rect(b,1,2,2,12,0x6a747d);rect(b,13,2,2,12,0x6a747d);
        }else{
            rect(b,3,1,10,14,c);rect(b,3,2,2,12,shade(c,30));rect(b,11,2,2,12,shade(c,-35));
            rect(b,2,4,12,2,0x42494d);rect(b,2,11,12,2,0x42494d);
            rect(b,5,6,6,4,0xd9d3bd);
            for(int i=0;i<=type-3;i++)rect(b,6+i*2,7,1,2,0x353b41);
        }
        rect(b,11,2,2,2,accent);if(lit){px(b,10,2,0xfffaad);px(b,12,3,0xffa43e);}
        return b;
    }
    static BufferedImage blueprint(int type){
        var b=image();rect(b,2,1,12,14,0x263e57);rect(b,3,2,10,12,0x487aa4);
        for(int x=4;x<13;x+=3)rect(b,x,3,1,10,0x568cb2);
        for(int y=4;y<13;y+=3)rect(b,4,y,8,1,0x568cb2);
        rect(b,5,5,6,6,0xd6e8ed);rect(b,6,6,4,4,0x487aa4);
        rect(b,7,3,2,3,0xd6e8ed);rect(b,7,10,2,3,0xd6e8ed);
        for(int i=0;i<=type;i++)px(b,4+i*2,13,0xffd17a);
        return b;
    }
    public static void main(String[] args)throws Exception{
        root=Path.of(args[0],"assets","deep_engineering","textures");
        try(var jar=new ZipFile(args[1])){vanillaStone=vanilla(jar,"stone");vanillaDeep=vanilla(jar,"deepslate");}
        for(int i=0;i<METALS.length;i++){
            String n=METALS[i];int c=COLORS[i];
            save(ore(n,c,false),"block/"+n+"_ore");save(ore(n,c,true),"block/deepslate_"+n+"_ore");
            save(panel(c),"block/"+n+"_block");save(ingot(c),"item/"+n+"_ingot");
            save(chunks(c,false),"item/raw_"+n);save(chunks(c,true),"item/crushed_"+n);
        }
        save(ingot(0xc48e45),"item/bronze_ingot");var plate=panel(0xc48e45);var small=image();
        for(int x=2;x<14;x++)for(int y=3;y<13;y++)px(small,x,y,plate.getRGB(x,y)&0xffffff);
        save(small,"item/bronze_plate");save(gear(),"item/mechanical_gear");
        save(head(0xa6aeb4),"item/drill_head");save(head(0x65c9d2),"item/hardened_drill_head");
        save(panel(0x667178),"block/machine_casing");var side=panel(0x545e64);
        for(int y=5;y<=11;y+=2)rect(side,4,y,8,1,0x232b30);save(side,"block/machine_side");
        for(String n:new String[]{"basic_drill","advanced_drill","ore_crusher","shaft_sinker"}){
            save(front(n,false),"block/"+n+"_front");save(front(n,true),"block/"+n+"_on_front");save(top(n),"block/"+n+"_top");
        }
        String[] charges={"quarry_tnt","heavy_tnt","deep_tnt","light_charge","mining_charge","deep_charge"};
        int[] colors={0xd88637,0x9d4248,0x494678,0xe2be46,0x49a08d,0x5474bd};
        for(int i=0;i<charges.length;i++)for(boolean lit:new boolean[]{false,true}){
            String name=charges[i]+(lit?"_on":"");
            save(explosive(colors[i],lit,false,i),"block/"+name+"_side");
            save(explosive(colors[i],lit,true,i),"block/"+name+"_top");
        }
        String[] plans={"basic_drill_blueprint","advanced_drill_blueprint","crusher_blueprint","shaft_blueprint"};
        for(int i=0;i<plans.length;i++)save(blueprint(i),"item/"+plans[i]);
        String[] industrial={"mini_quarry","industrial_quarry","mega_quarry","quarry_depot","industrial_silo","quarry_marker","item_pipe","extraction_pipe","express_pipe"};
        int[] industrialColors={0xc6a24e,0xd78c38,0x596ea0,0x718078,0x536d7a,0xd9b044,0x84a8ad,0xc79248,0x7594c7};
        for(int i=0;i<industrial.length;i++){
            String name=industrial[i];int c=industrialColors[i];var b=panel(i>=6?0x36464c:0x505960);
            if(i>=6){
                rect(b,2,2,12,12,0x57727a);
                for(int x=3;x<13;x++)for(int y=3;y<13;y++)b.setRGB(x,y,((x+y)%5==0)?0xff8aaab1:0x70405d66);
                rect(b,1,1,2,14,c);rect(b,13,1,2,14,c);rect(b,1,1,14,2,c);rect(b,1,13,14,2,c);
                px(b,4,4,0xd0e7e8);save(b,"block/"+name);continue;
            }
            if(i<=2){
                rect(b,2,3,12,10,0x28343b);for(int k=0;k<=i;k++)rect(b,4+k*3,5,2,6,c);rect(b,3,12,10,1,c);
            }else if(i==5){
                rect(b,3,3,10,10,c);rect(b,5,5,6,6,0x39464d);rect(b,7,3,2,10,0xe9d694);rect(b,3,7,10,2,0xe9d694);
            }else{
                rect(b,2,2,12,12,c);for(int y=4;y<13;y+=3)rect(b,3,y,10,1,shade(c,-45));rect(b,6,6,4,4,0x26373e);
            }
            save(b,"block/"+name);
            if(i<=2){px(b,12,2,0x65ef83);px(b,13,2,0x65ef83);save(b,"block/"+name+"_on");}
        }
        var survey=blueprint(2);rect(survey,3,3,10,2,0xd9c071);rect(survey,7,4,2,8,0xe8eddf);save(survey,"item/survey_tool");
        String[] utility={"fluid_pipe","power_pipe","coal_generator","fluid_pump","fluid_tank"};
        int[] uc={0x4ab3c4,0xe6b33d,0xc68048,0x459fa7,0x47768b};
        for(int i=0;i<utility.length;i++){
            String name=utility[i];int c=uc[i];var b=panel(0x46525b);
            if(i<2){
                for(int x=2;x<14;x++)for(int y=2;y<14;y++)b.setRGB(x,y,0x70000000|shade(c,-35));
                rect(b,1,1,2,14,c);rect(b,13,1,2,14,c);rect(b,1,1,14,2,c);rect(b,1,13,14,2,c);
                if(i==1){rect(b,7,3,2,10,0xffd679);rect(b,5,7,6,2,0xffd679);}
                save(b,"block/"+name);continue;
            }
            rect(b,2,2,12,12,shade(c,-32));rect(b,3,3,10,10,c);
            if(i==2){rect(b,4,5,8,7,0x333237);for(int x=5;x<12;x+=2)rect(b,x,6,1,5,0xd18c45);}
            if(i==3){rect(b,4,4,8,8,0x2d4752);rect(b,6,3,4,10,0x9ac4cb);rect(b,3,6,10,4,0x9ac4cb);}
            if(i==4){rect(b,5,3,6,10,0x263e4d);rect(b,6,7,4,5,0x58a8bf);rect(b,2,3,2,10,0xa0b1b8);rect(b,12,3,2,10,0xa0b1b8);}
            save(b,"block/"+name);px(b,12,2,0x72ef8b);px(b,13,2,0x72ef8b);save(b,"block/"+name+"_on");
        }
        String[] quick={"mini_quarry_blueprint","industrial_quarry_blueprint","mega_quarry_blueprint"};
        for(int i=0;i<quick.length;i++){
            var b=blueprint(i);rect(b,4,4,8,8,0x263e57);rect(b,5,5,6,6,0xe2be67);
            rect(b,6,6,4,4,0x487aa4);rect(b,7,7,2,2,0xd5e9ef);save(b,"item/"+quick[i]);
        }
    }
}
