/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.Structure;
import dev.terrainpainter.core.TerrainMap;

public record Placement(String key, int x, int z, int width, int length, int rotation, boolean mirror, Align align, int sink) {
    public static Placement centred(Structure s, int cx, int cz, int rotation, boolean mirror, Align align, int sink) {
        int w = (rotation & 1) == 0 ? s.sizeX : s.sizeZ;
        int l = (rotation & 1) == 0 ? s.sizeZ : s.sizeX;
        return new Placement(s.key, cx - w / 2, cz - l / 2, w, l, rotation, mirror, align, sink);
    }

    public int centreX() {
        return this.x + this.width / 2;
    }

    public int centreZ() {
        return this.z + this.length / 2;
    }

    public int clipDepth(Placement o) {
        int overlapX = Math.min(this.x + this.width, o.x + o.width) - Math.max(this.x, o.x);
        int overlapZ = Math.min(this.z + this.length, o.z + o.length) - Math.max(this.z, o.z);
        return overlapX <= 0 || overlapZ <= 0 ? 0 : Math.min(overlapX, overlapZ);
    }

    public boolean contains(Placement o) {
        return o.x >= this.x && o.z >= this.z && o.x + o.width <= this.x + this.width && o.z + o.length <= this.z + this.length;
    }

    /*
     * Exception decompiling
     */
    public int baseY(TerrainMap map) {
        /*
         * This method has failed to decompile.  When submitting a bug report, please provide this stack trace, and (if you hold appropriate legal rights) the relevant class file.
         * 
         * java.lang.ClassCastException: class org.benf.cfr.reader.bytecode.analysis.opgraph.Op03SimpleStatement cannot be cast to class org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement (org.benf.cfr.reader.bytecode.analysis.opgraph.Op03SimpleStatement and org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement are in unnamed module of loader 'app')
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.op4rewriters.SwitchExpressionRewriter$LValueSingleUsageCheckingRewriter.rewriteExpression(SwitchExpressionRewriter.java:96)
         *     at org.benf.cfr.reader.bytecode.analysis.parse.expression.LValueExpression.applyExpressionRewriter(LValueExpression.java:84)
         *     at org.benf.cfr.reader.bytecode.analysis.parse.rewriters.AbstractExpressionRewriter.rewriteExpression(AbstractExpressionRewriter.java:14)
         *     at org.benf.cfr.reader.bytecode.analysis.parse.rewriters.ExpressionRewriterHelper.applyForwards(ExpressionRewriterHelper.java:12)
         *     at org.benf.cfr.reader.bytecode.analysis.parse.expression.StaticFunctionInvokation.applyExpressionRewriterToArgs(StaticFunctionInvokation.java:103)
         *     at org.benf.cfr.reader.bytecode.analysis.parse.expression.StaticFunctionInvokation.applyExpressionRewriter(StaticFunctionInvokation.java:90)
         *     at org.benf.cfr.reader.bytecode.analysis.parse.rewriters.AbstractExpressionRewriter.rewriteExpression(AbstractExpressionRewriter.java:14)
         *     at org.benf.cfr.reader.bytecode.analysis.parse.statement.AssignmentSimple.rewriteExpressions(AssignmentSimple.java:167)
         *     at org.benf.cfr.reader.bytecode.analysis.structured.statement.StructuredFor.rewriteExpressions(StructuredFor.java:194)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.op4rewriters.transformers.ExpressionRewriterTransformer.transform(ExpressionRewriterTransformer.java:24)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.transform(Op04StructuredStatement.java:680)
         *     at org.benf.cfr.reader.bytecode.analysis.structured.statement.Block.transformStructuredChildren(Block.java:421)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.op4rewriters.transformers.ExpressionRewriterTransformer.transform(ExpressionRewriterTransformer.java:25)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.transform(Op04StructuredStatement.java:680)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.op4rewriters.SwitchExpressionRewriter.rewriteBlockSwitches(SwitchExpressionRewriter.java:140)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.op4rewriters.SwitchExpressionRewriter.transform(SwitchExpressionRewriter.java:71)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.switchExpression(Op04StructuredStatement.java:101)
         *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysisInner(CodeAnalyser.java:909)
         *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysisOrWrapFail(CodeAnalyser.java:278)
         *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysis(CodeAnalyser.java:201)
         *     at org.benf.cfr.reader.entities.attributes.AttributeCode.analyse(AttributeCode.java:94)
         *     at org.benf.cfr.reader.entities.Method.analyse(Method.java:531)
         *     at org.benf.cfr.reader.entities.ClassFile.analyseMid(ClassFile.java:1055)
         *     at org.benf.cfr.reader.entities.ClassFile.analyseTop(ClassFile.java:942)
         *     at org.benf.cfr.reader.Driver.doJarVersionTypes(Driver.java:257)
         *     at org.benf.cfr.reader.Driver.doJar(Driver.java:139)
         *     at org.benf.cfr.reader.CfrDriverImpl.analyse(CfrDriverImpl.java:76)
         *     at org.benf.cfr.reader.Main.main(Main.java:54)
         */
        throw new IllegalStateException("Decompilation failed");
    }

    public int[] toMap(Structure s, int lx, int lz) {
        int[] nArray;
        int mx = this.mirror ? s.sizeX - 1 - lx : lx;
        switch (this.rotation & 3) {
            case 0: {
                int[] nArray2 = new int[2];
                nArray2[0] = this.x + mx;
                nArray = nArray2;
                nArray2[1] = this.z + lz;
                break;
            }
            case 1: {
                int[] nArray3 = new int[2];
                nArray3[0] = this.x + s.sizeZ - 1 - lz;
                nArray = nArray3;
                nArray3[1] = this.z + mx;
                break;
            }
            case 2: {
                int[] nArray4 = new int[2];
                nArray4[0] = this.x + s.sizeX - 1 - mx;
                nArray = nArray4;
                nArray4[1] = this.z + s.sizeZ - 1 - lz;
                break;
            }
            default: {
                int[] nArray5 = new int[2];
                nArray5[0] = this.x + lz;
                nArray = nArray5;
                nArray5[1] = this.z + s.sizeX - 1 - mx;
            }
        }
        return nArray;
    }

    public int stateAt(Structure s, int mapX, int dy, int mapZ) {
        int u = mapX - this.x;
        int v = mapZ - this.z;
        if (u < 0 || v < 0 || u >= this.width || v >= this.length || dy < 0 || dy >= s.sizeY) {
            return -1;
        }
        int lx = this.localX(s, u, v);
        return s.stateAt(lx, dy, this.localZ(s, u, v));
    }

    private int localX(Structure s, int u, int v) {
        int rx = switch (this.rotation & 3) {
            case 0 -> u;
            case 1 -> v;
            case 2 -> s.sizeX - 1 - u;
            default -> s.sizeX - 1 - v;
        };
        return this.mirror ? s.sizeX - 1 - rx : rx;
    }

    private int localZ(Structure s, int u, int v) {
        return switch (this.rotation & 3) {
            case 0 -> v;
            case 1 -> s.sizeZ - 1 - u;
            case 2 -> s.sizeZ - 1 - v;
            default -> u;
        };
    }

    public static enum Align {
        LOWEST,
        AVERAGE,
        HIGHEST;

    }
}

