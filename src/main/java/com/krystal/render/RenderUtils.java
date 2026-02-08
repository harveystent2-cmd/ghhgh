package com.krystal.render;

import com.krystal.util.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import java.awt.Color;

public class RenderUtils {
    private static long startTime = System.currentTimeMillis();
    private static float getTime() { return (System.currentTimeMillis() - startTime) / 1000f; }
    public static float getPulse(float speed, float min, float max) {
        return min + (max - min) * (0.5f + 0.5f * (float) Math.sin(getTime() * speed));
    }

    public static void drawBox(WorldRenderContext context, Box box, Color color) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        float am = RenderPipeline.getAlphaMultiplier();
        float r = color.getRed()/255f, g = color.getGreen()/255f, b = color.getBlue()/255f, a = (color.getAlpha()/255f) * am;
        Vec3d cam = context.camera().getPos(); MatrixStack mat = context.matrixStack();
        mat.push(); mat.translate(-cam.x, -cam.y, -cam.z);
        RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.disableCull();
        RenderSystem.disableDepthTest(); RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        Matrix4f m = mat.peek().getPositionMatrix();
        float x1=(float)box.minX,y1=(float)box.minY,z1=(float)box.minZ,x2=(float)box.maxX,y2=(float)box.maxY,z2=(float)box.maxZ;
        buf.vertex(m,x1,y1,z1).color(r,g,b,a);buf.vertex(m,x2,y1,z1).color(r,g,b,a);buf.vertex(m,x2,y1,z2).color(r,g,b,a);buf.vertex(m,x1,y1,z2).color(r,g,b,a);
        buf.vertex(m,x1,y2,z1).color(r,g,b,a);buf.vertex(m,x1,y2,z2).color(r,g,b,a);buf.vertex(m,x2,y2,z2).color(r,g,b,a);buf.vertex(m,x2,y2,z1).color(r,g,b,a);
        buf.vertex(m,x1,y1,z2).color(r,g,b,a);buf.vertex(m,x2,y1,z2).color(r,g,b,a);buf.vertex(m,x2,y2,z2).color(r,g,b,a);buf.vertex(m,x1,y2,z2).color(r,g,b,a);
        buf.vertex(m,x1,y1,z1).color(r,g,b,a);buf.vertex(m,x1,y2,z1).color(r,g,b,a);buf.vertex(m,x2,y2,z1).color(r,g,b,a);buf.vertex(m,x2,y1,z1).color(r,g,b,a);
        buf.vertex(m,x1,y1,z1).color(r,g,b,a);buf.vertex(m,x1,y1,z2).color(r,g,b,a);buf.vertex(m,x1,y2,z2).color(r,g,b,a);buf.vertex(m,x1,y2,z1).color(r,g,b,a);
        buf.vertex(m,x2,y1,z1).color(r,g,b,a);buf.vertex(m,x2,y2,z1).color(r,g,b,a);buf.vertex(m,x2,y2,z2).color(r,g,b,a);buf.vertex(m,x2,y1,z2).color(r,g,b,a);
        BufferRenderer.drawWithGlobalProgram(buf.end());
        RenderSystem.enableDepthTest();RenderSystem.enableCull();RenderSystem.disableBlend();mat.pop();
    }

    public static void drawOutline(WorldRenderContext context, Box box, Color color) {
        MinecraftClient mc = MinecraftClient.getInstance(); if (mc.player == null) return;
        float r=color.getRed()/255f,g=color.getGreen()/255f,b=color.getBlue()/255f;
        Vec3d cam=context.camera().getPos();MatrixStack mat=context.matrixStack();
        mat.push();mat.translate(-cam.x,-cam.y,-cam.z);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();
        RenderSystem.disableDepthTest();RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);RenderSystem.lineWidth(2.0f);
        Tessellator tess=Tessellator.getInstance();BufferBuilder buf=tess.begin(VertexFormat.DrawMode.DEBUG_LINES,VertexFormats.POSITION_COLOR);
        Matrix4f m=mat.peek().getPositionMatrix();
        float x1=(float)box.minX,y1=(float)box.minY,z1=(float)box.minZ,x2=(float)box.maxX,y2=(float)box.maxY,z2=(float)box.maxZ;
        buf.vertex(m,x1,y1,z1).color(r,g,b,1f);buf.vertex(m,x2,y1,z1).color(r,g,b,1f);
        buf.vertex(m,x2,y1,z1).color(r,g,b,1f);buf.vertex(m,x2,y1,z2).color(r,g,b,1f);
        buf.vertex(m,x2,y1,z2).color(r,g,b,1f);buf.vertex(m,x1,y1,z2).color(r,g,b,1f);
        buf.vertex(m,x1,y1,z2).color(r,g,b,1f);buf.vertex(m,x1,y1,z1).color(r,g,b,1f);
        buf.vertex(m,x1,y2,z1).color(r,g,b,1f);buf.vertex(m,x2,y2,z1).color(r,g,b,1f);
        buf.vertex(m,x2,y2,z1).color(r,g,b,1f);buf.vertex(m,x2,y2,z2).color(r,g,b,1f);
        buf.vertex(m,x2,y2,z2).color(r,g,b,1f);buf.vertex(m,x1,y2,z2).color(r,g,b,1f);
        buf.vertex(m,x1,y2,z2).color(r,g,b,1f);buf.vertex(m,x1,y2,z1).color(r,g,b,1f);
        buf.vertex(m,x1,y1,z1).color(r,g,b,1f);buf.vertex(m,x1,y2,z1).color(r,g,b,1f);
        buf.vertex(m,x2,y1,z1).color(r,g,b,1f);buf.vertex(m,x2,y2,z1).color(r,g,b,1f);
        buf.vertex(m,x2,y1,z2).color(r,g,b,1f);buf.vertex(m,x2,y2,z2).color(r,g,b,1f);
        buf.vertex(m,x1,y1,z2).color(r,g,b,1f);buf.vertex(m,x1,y2,z2).color(r,g,b,1f);
        BufferRenderer.drawWithGlobalProgram(buf.end());
        RenderSystem.enableDepthTest();RenderSystem.enableCull();RenderSystem.disableBlend();RenderSystem.lineWidth(1f);mat.pop();
    }

    public static void drawTracer(WorldRenderContext context, Vec3d target, Color color, float delta) {
        MinecraftClient mc=MinecraftClient.getInstance();if(mc.player==null)return;
        Vec3d cam=context.camera().getPos();MatrixStack mat=context.matrixStack();
        float yaw=(float)Math.toRadians(context.camera().getYaw()),pitch=(float)Math.toRadians(context.camera().getPitch());
        Vec3d start=cam.add(-Math.sin(yaw)*Math.cos(pitch)*0.5,-Math.sin(pitch)*0.5,Math.cos(yaw)*Math.cos(pitch)*0.5);
        mat.push();mat.translate(-cam.x,-cam.y,-cam.z);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();
        RenderSystem.disableDepthTest();RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);RenderSystem.lineWidth(1.5f);
        float r=color.getRed()/255f,g=color.getGreen()/255f,b=color.getBlue()/255f;
        Tessellator tess=Tessellator.getInstance();BufferBuilder buf=tess.begin(VertexFormat.DrawMode.DEBUG_LINES,VertexFormats.POSITION_COLOR);
        Matrix4f m=mat.peek().getPositionMatrix();
        buf.vertex(m,(float)start.x,(float)start.y,(float)start.z).color(r,g,b,1f);
        buf.vertex(m,(float)target.x,(float)target.y,(float)target.z).color(r,g,b,0.4f);
        BufferRenderer.drawWithGlobalProgram(buf.end());
        RenderSystem.enableDepthTest();RenderSystem.enableCull();RenderSystem.disableBlend();RenderSystem.lineWidth(1f);mat.pop();
    }

    /** Flat circle in world space for JumpESP */
    public static void drawCircle(WorldRenderContext context, double cx, double cy, double cz, float radius, Color color, float lineWidth) {
        MinecraftClient mc=MinecraftClient.getInstance();if(mc.player==null)return;
        Vec3d cam=context.camera().getPos();MatrixStack mat=context.matrixStack();
        mat.push();mat.translate(-cam.x,-cam.y,-cam.z);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();
        RenderSystem.disableDepthTest();RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);RenderSystem.lineWidth(lineWidth);
        float r=color.getRed()/255f,g=color.getGreen()/255f,b=color.getBlue()/255f,a=color.getAlpha()/255f;
        int seg=48;Tessellator tess=Tessellator.getInstance();
        BufferBuilder buf=tess.begin(VertexFormat.DrawMode.DEBUG_LINES,VertexFormats.POSITION_COLOR);
        Matrix4f m=mat.peek().getPositionMatrix();
        for(int i=0;i<seg;i++){
            float a1=(float)(i*Math.PI*2/seg),a2=(float)((i+1)*Math.PI*2/seg);
            buf.vertex(m,(float)cx+(float)Math.cos(a1)*radius,(float)cy,(float)cz+(float)Math.sin(a1)*radius).color(r,g,b,a);
            buf.vertex(m,(float)cx+(float)Math.cos(a2)*radius,(float)cy,(float)cz+(float)Math.sin(a2)*radius).color(r,g,b,a);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
        RenderSystem.enableDepthTest();RenderSystem.enableCull();RenderSystem.disableBlend();RenderSystem.lineWidth(1f);mat.pop();
    }

    /** Wireframe ronin hat above player */
    public static void drawRoninHat(WorldRenderContext context, double px, double py, double pz, Color color) {
        MinecraftClient mc=MinecraftClient.getInstance();if(mc.player==null)return;
        Vec3d cam=context.camera().getPos();MatrixStack mat=context.matrixStack();
        mat.push();mat.translate(-cam.x,-cam.y,-cam.z);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();
        RenderSystem.disableDepthTest();RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);RenderSystem.lineWidth(2.0f);
        float r=color.getRed()/255f,g=color.getGreen()/255f,b=color.getBlue()/255f;
        Tessellator tess=Tessellator.getInstance();BufferBuilder buf=tess.begin(VertexFormat.DrawMode.DEBUG_LINES,VertexFormats.POSITION_COLOR);
        Matrix4f m=mat.peek().getPositionMatrix();
        float hatBase=(float)py+2.1f,hatTip=hatBase+0.5f,brimY=hatBase-0.05f;
        float baseR=0.35f,brimR=0.6f;int seg=16;
        for(int i=0;i<seg;i++){
            float ang=(float)(i*Math.PI*2/seg);
            float bx=(float)px+(float)Math.cos(ang)*baseR,bz=(float)pz+(float)Math.sin(ang)*baseR;
            buf.vertex(m,(float)px,hatTip,(float)pz).color(r,g,b,1f);buf.vertex(m,bx,hatBase,bz).color(r,g,b,1f);
        }
        for(int i=0;i<seg;i++){
            float a1=(float)(i*Math.PI*2/seg),a2=(float)((i+1)*Math.PI*2/seg);
            buf.vertex(m,(float)px+(float)Math.cos(a1)*baseR,hatBase,(float)pz+(float)Math.sin(a1)*baseR).color(r,g,b,1f);
            buf.vertex(m,(float)px+(float)Math.cos(a2)*baseR,hatBase,(float)pz+(float)Math.sin(a2)*baseR).color(r,g,b,1f);
        }
        for(int i=0;i<seg;i++){
            float a1=(float)(i*Math.PI*2/seg),a2=(float)((i+1)*Math.PI*2/seg);
            buf.vertex(m,(float)px+(float)Math.cos(a1)*brimR,brimY,(float)pz+(float)Math.sin(a1)*brimR).color(r,g,b,0.8f);
            buf.vertex(m,(float)px+(float)Math.cos(a2)*brimR,brimY,(float)pz+(float)Math.sin(a2)*brimR).color(r,g,b,0.8f);
        }
        for(int i=0;i<seg;i+=2){
            float ang=(float)(i*Math.PI*2/seg);
            buf.vertex(m,(float)px+(float)Math.cos(ang)*baseR,hatBase,(float)pz+(float)Math.sin(ang)*baseR).color(r,g,b,0.6f);
            buf.vertex(m,(float)px+(float)Math.cos(ang)*brimR,brimY,(float)pz+(float)Math.sin(ang)*brimR).color(r,g,b,0.6f);
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
        RenderSystem.enableDepthTest();RenderSystem.enableCull();RenderSystem.disableBlend();RenderSystem.lineWidth(1f);mat.pop();
    }

    // GLOW methods
    public static void drawGlowBox(WorldRenderContext c,Box b,Color col){float p=getPulse(2.5f,0.6f,1f);drawBox(c,b,new Color(col.getRed(),col.getGreen(),col.getBlue(),Math.min(255,(int)(col.getAlpha()*p))));}
    public static void drawGlowOutline(WorldRenderContext c,Box b,Color col){float p=getPulse(2f,0.85f,1f);float r=col.getRed()/255f,g=col.getGreen()/255f,bl=col.getBlue()/255f;drawOutlinePass(c,b,r,g,bl,0.15f*p,4f,0.03);drawOutlinePass(c,b,r,g,bl,0.3f*p,3f,0.015);drawOutlinePass(c,b,r,g,bl,1f*p,2f,0);}

    private static void drawOutlinePass(WorldRenderContext context,Box box,float r,float g,float b,float a,float lw,double exp){
        MinecraftClient mc=MinecraftClient.getInstance();if(mc.player==null)return;
        Vec3d cam=context.camera().getPos();MatrixStack mat=context.matrixStack();
        mat.push();mat.translate(-cam.x,-cam.y,-cam.z);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();RenderSystem.disableDepthTest();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);RenderSystem.lineWidth(lw);
        Tessellator tess=Tessellator.getInstance();BufferBuilder buf=tess.begin(VertexFormat.DrawMode.DEBUG_LINES,VertexFormats.POSITION_COLOR);
        Matrix4f m=mat.peek().getPositionMatrix();
        float x1=(float)(box.minX-exp),y1=(float)(box.minY-exp),z1=(float)(box.minZ-exp),x2=(float)(box.maxX+exp),y2=(float)(box.maxY+exp),z2=(float)(box.maxZ+exp);
        buf.vertex(m,x1,y1,z1).color(r,g,b,a);buf.vertex(m,x2,y1,z1).color(r,g,b,a);buf.vertex(m,x2,y1,z1).color(r,g,b,a);buf.vertex(m,x2,y1,z2).color(r,g,b,a);
        buf.vertex(m,x2,y1,z2).color(r,g,b,a);buf.vertex(m,x1,y1,z2).color(r,g,b,a);buf.vertex(m,x1,y1,z2).color(r,g,b,a);buf.vertex(m,x1,y1,z1).color(r,g,b,a);
        buf.vertex(m,x1,y2,z1).color(r,g,b,a);buf.vertex(m,x2,y2,z1).color(r,g,b,a);buf.vertex(m,x2,y2,z1).color(r,g,b,a);buf.vertex(m,x2,y2,z2).color(r,g,b,a);
        buf.vertex(m,x2,y2,z2).color(r,g,b,a);buf.vertex(m,x1,y2,z2).color(r,g,b,a);buf.vertex(m,x1,y2,z2).color(r,g,b,a);buf.vertex(m,x1,y2,z1).color(r,g,b,a);
        buf.vertex(m,x1,y1,z1).color(r,g,b,a);buf.vertex(m,x1,y2,z1).color(r,g,b,a);buf.vertex(m,x2,y1,z1).color(r,g,b,a);buf.vertex(m,x2,y2,z1).color(r,g,b,a);
        buf.vertex(m,x2,y1,z2).color(r,g,b,a);buf.vertex(m,x2,y2,z2).color(r,g,b,a);buf.vertex(m,x1,y1,z2).color(r,g,b,a);buf.vertex(m,x1,y2,z2).color(r,g,b,a);
        BufferRenderer.drawWithGlobalProgram(buf.end());
        RenderSystem.enableDepthTest();RenderSystem.enableCull();RenderSystem.disableBlend();RenderSystem.lineWidth(1f);mat.pop();
    }

    public static void drawGlowTracer(WorldRenderContext context,Vec3d target,Color color,float delta){
        MinecraftClient mc=MinecraftClient.getInstance();if(mc.player==null)return;
        Vec3d cam=context.camera().getPos();
        float yaw=(float)Math.toRadians(context.camera().getYaw()),pitch=(float)Math.toRadians(context.camera().getPitch());
        Vec3d start=cam.add(-Math.sin(yaw)*Math.cos(pitch)*0.5,-Math.sin(pitch)*0.5,Math.cos(yaw)*Math.cos(pitch)*0.5);
        drawTracerPass(context,start,target,color,cam,0.2f,3.5f);drawTracerPass(context,start,target,color,cam,0.9f,1.5f);
    }

    private static void drawTracerPass(WorldRenderContext context,Vec3d start,Vec3d target,Color color,Vec3d cam,float aMul,float lw){
        MatrixStack mat=context.matrixStack();mat.push();mat.translate(-cam.x,-cam.y,-cam.z);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();RenderSystem.disableDepthTest();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);RenderSystem.lineWidth(lw);
        float r=color.getRed()/255f,g=color.getGreen()/255f,b=color.getBlue()/255f;
        Tessellator tess=Tessellator.getInstance();BufferBuilder buf=tess.begin(VertexFormat.DrawMode.DEBUG_LINES,VertexFormats.POSITION_COLOR);
        Matrix4f m=mat.peek().getPositionMatrix();
        for(int i=0;i<12;i++){float t1=(float)i/12,t2=(float)(i+1)/12;
            buf.vertex(m,(float)(start.x+(target.x-start.x)*t1),(float)(start.y+(target.y-start.y)*t1),(float)(start.z+(target.z-start.z)*t1)).color(r,g,b,aMul*(1f-t1*0.6f));
            buf.vertex(m,(float)(start.x+(target.x-start.x)*t2),(float)(start.y+(target.y-start.y)*t2),(float)(start.z+(target.z-start.z)*t2)).color(r,g,b,aMul*(1f-t2*0.6f));
        }
        BufferRenderer.drawWithGlobalProgram(buf.end());
        RenderSystem.enableDepthTest();RenderSystem.enableCull();RenderSystem.disableBlend();RenderSystem.lineWidth(1f);mat.pop();
    }
}
