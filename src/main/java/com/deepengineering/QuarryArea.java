package com.deepengineering;

public final class QuarryArea {
    private final int[] vertices;
    public final int minX,maxX,minZ,maxZ;
    private QuarryArea(int[] v) {
        vertices=v.clone();int a=v[0],b=a,c=v[1],d=c;
        for(int i=2;i<v.length;i+=2){a=Math.min(a,v[i]);b=Math.max(b,v[i]);c=Math.min(c,v[i+1]);d=Math.max(d,v[i+1]);}
        minX=a;maxX=b;minZ=c;maxZ=d;
    }
    public static QuarryArea create(int[] input,int limit){
        if(input.length<4||input.length>64||input.length%2!=0)return null;
        int[] v=input.clone();
        for(int i:v)if(Math.abs((long)i)>30000000L)return null;
        if(v.length==4){
            if(v[0]==v[2]||v[1]==v[3])return null;
            v=new int[]{v[0],v[1],v[2],v[1],v[2],v[3],v[0],v[3]};
        }
        QuarryArea a=new QuarryArea(v);if(a.width()>limit||a.length()>limit)return null;
        int n=v.length/2;long area=0;
        for(int i=0;i<n;i++){
            int k=(i+1)%n,x=v[2*i],z=v[2*i+1],xx=v[2*k],zz=v[2*k+1];
            if(x==xx&&z==zz)return null;
            area+=(long)x*zz-(long)xx*z;
            for(int q=i+1;q<n;q++){
                int r=(q+1)%n;if(q==k||r==i)continue;
                if(intersects(x,z,xx,zz,v[2*q],v[2*q+1],v[2*r],v[2*r+1]))return null;
            }
        }
        return area==0?null:a;
    }
    private static long cross(int ax,int az,int bx,int bz,int cx,int cz){return (long)(bx-ax)*(cz-az)-(long)(bz-az)*(cx-ax);}
    private static boolean on(int ax,int az,int bx,int bz,int x,int z){
        return cross(ax,az,bx,bz,x,z)==0&&x>=Math.min(ax,bx)&&x<=Math.max(ax,bx)&&z>=Math.min(az,bz)&&z<=Math.max(az,bz);
    }
    private static boolean intersects(int ax,int az,int bx,int bz,int cx,int cz,int dx,int dz){
        long a=cross(ax,az,bx,bz,cx,cz),b=cross(ax,az,bx,bz,dx,dz),c=cross(cx,cz,dx,dz,ax,az),d=cross(cx,cz,dx,dz,bx,bz);
        return (a==0&&on(ax,az,bx,bz,cx,cz))||(b==0&&on(ax,az,bx,bz,dx,dz))||(c==0&&on(cx,cz,dx,dz,ax,az))||(d==0&&on(cx,cz,dx,dz,bx,bz))||((a>0)!=(b>0)&&(c>0)!=(d>0));
    }
    public boolean contains(int x,int z){
        if(x<minX||x>maxX||z<minZ||z>maxZ)return false;
        boolean inside=false;int n=vertices.length/2;
        for(int i=0,k=n-1;i<n;k=i++){
            int ax=vertices[2*k],az=vertices[2*k+1],bx=vertices[2*i],bz=vertices[2*i+1];
            if(on(ax,az,bx,bz,x,z))return true;
            if((az>z)!=(bz>z)&&x<(double)(bx-ax)*(z-az)/(bz-az)+ax)inside=!inside;
        }
        return inside;
    }
    public int width(){return maxX-minX+1;}
    public int length(){return maxZ-minZ+1;}
    public int[] vertices(){return vertices.clone();}
}
