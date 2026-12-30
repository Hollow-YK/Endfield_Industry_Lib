package endfieldindustrylib.EFworld.blocks.AICTransport;

import arc.graphics.Color;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.struct.Seq;
import arc.util.Eachable;
import arc.util.Time;
import mindustry.entities.units.BuildPlan;
import mindustry.graphics.MultiPacker;
import mindustry.type.Category;
import mindustry.world.Block;
import mindustry.world.meta.BlockGroup;
import mindustry.type.Item;
import mindustry.type.ItemStack;
import mindustry.gen.Building;
import mindustry.world.Tile;
import mindustry.world.Edges;
import arc.util.io.*;
import mindustry.Vars;

public class Converger extends Block {
    public TextureRegion baseRegion, baseCellRegion, cellRegion, selectRegion;

    public Converger(String name) {
        super(name);
        rotate = true;
        solid = true;
        destructible = true;
        hasItems = true;
        itemCapacity = 1;
        unloadable = false;
        health = 40;
        size = 1;
        group = BlockGroup.transportation;
        category = Category.distribution;
        requirements(Category.distribution, ItemStack.with());
        
        update = true;
        buildType = ConvergerBuild::new;
    }

    @Override
    public void load() {
        super.load();
        baseRegion = TransportLayers.opt(name + "-base");
        baseCellRegion = TransportLayers.opt(name + "-base-cell");
        cellRegion = TransportLayers.opt(name + "-cell");
        selectRegion = TransportLayers.opt(name + "-select");
        String pfx = minfo.mod != null ? minfo.mod.name + "-" : "";
        TransportLayers.loadArrows(pfx);
    }

    @Override
    public TextureRegion[] icons() {
        Seq<TextureRegion> list = new Seq<>(4);
        if (baseRegion != null) list.add(baseRegion);
        if (baseCellRegion != null) list.add(baseCellRegion);
        list.add(region);
        if (cellRegion != null) list.add(cellRegion);
        return list.toArray(TextureRegion.class);
    }

    @Override
    public void createIcons(MultiPacker packer) {
        super.createIcons(packer);
        TransportLayers.createCompositeIcon(packer, "block-" + name + "-full", baseRegion, baseCellRegion, region, cellRegion, selectRegion);
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list) {
        TransportLayers.draw(baseRegion, baseCellRegion, region, cellRegion, plan.drawx(), plan.drawy(), plan.rotation * 90f, TransportLayers.planTeamColor());
    }

    @Override
    public void drawOverlay(float x, float y, int rotation) {
        TransportLayers.select(selectRegion, x, y, rotation * 90f);
    }

    public class ConvergerBuild extends Building {
        private int nextInputDir = 0;
        private Item storedItem = null;
        private int timer = 0;
        private boolean canAccept = true;  // 是否允许接受物品
        private static final int TICK_INTERVAL = 120;  // 2 秒 = 120 帧 (60fps)
        private static final int IDLE_SKIP_TICKS = 2;  // 空载时每个输入口最多等待 2 帧后自动切换，避免缺口卡死
        private final float[] lastArrowIn = {
            -TransportLayers.ARROW_COOLDOWN, -TransportLayers.ARROW_COOLDOWN,
            -TransportLayers.ARROW_COOLDOWN, -TransportLayers.ARROW_COOLDOWN
        };
        private final float[] lastArrowOut = {
            -TransportLayers.ARROW_COOLDOWN, -TransportLayers.ARROW_COOLDOWN,
            -TransportLayers.ARROW_COOLDOWN, -TransportLayers.ARROW_COOLDOWN
        };

        private int nextValidInputDir(int cur) {
            int outputDir = Mathf.mod(rotation, 4);
            int d = Mathf.mod(cur, 4);
            do {
                d = (d + 1) % 4;
            } while (d == outputDir);
            return d;
        }

        @Override
        public void created() {
            super.created();
            int outputDir = Mathf.mod(rotation, 4);
            if (nextInputDir == outputDir) {
                nextInputDir = nextValidInputDir(nextInputDir);
            }
        }

        @Override
        public void draw() {
            TransportLayers.draw(baseRegion, baseCellRegion, region, cellRegion, x, y, drawrot(), team.color);
        }

        @Override
        public boolean acceptItem(Building source, Item item) {
            // 已有物品，拒绝所有输入
            if (storedItem != null || items.total() > 0) return false;
            if (source == null || source.tile == null) return false;

            Tile facing = Edges.getFacingEdge(source.tile, tile);
            if (facing == null) return false;

            // 统一使用 tile.relativeTo(facing)：0右/1上/2左/3下，与 nearby()/rotation 一致
            int inDir = tile.relativeTo(facing);
            int outputDir = Mathf.mod(rotation, 4);
            if (inDir < 0 || inDir >= 4 || inDir == outputDir) return false;

            if (nextInputDir == outputDir) {
                nextInputDir = nextValidInputDir(nextInputDir);
            }
            return inDir == nextInputDir;
        }

        @Override
        public void handleItem(Building source, Item item) {
            int inDir = -1;
            if (source != null && source.tile != null) {
                Tile facing = Edges.getFacingEdge(source.tile, tile);
                inDir = facing != null ? tile.relativeTo(facing) : -1;
                if (inDir >= 0 && inDir < 4 && (Time.time - lastArrowIn[inDir] >= TransportLayers.ARROW_COOLDOWN || Time.time < lastArrowIn[inDir])) {
                    lastArrowIn[inDir] = Time.time;
                    TransportLayers.spawnArrowIn(x, y, inDir, Color.white);
                }
            }
            storedItem = item;
            items.add(item, 1);

            // 推进下一个轮询输入方向（跳过输出方向 outputDir）
            nextInputDir = nextValidInputDir(inDir >= 0 ? inDir : nextInputDir);

            canAccept = false;  // 接受后禁止再接受
            timer = 0;
            noSleep();
        }

        @Override
        public void updateTile() {
            // 自愈：避免 storedItem 与 items 不同步
            if (storedItem == null && items.any()) {
                storedItem = items.first();
            }

            // 有物品时：等待TICK_INTERVAL帧后尝试输出
            if (storedItem != null) {
                if (timer >= TICK_INTERVAL) {
                    int outputDir = Mathf.mod(rotation, 4);
                    Building out = nearby(outputDir);

                    if (out != null && out.team == team && out.acceptItem(this, storedItem)) {
                        out.handleItem(this, storedItem);
                        if (Time.time - lastArrowOut[outputDir] >= TransportLayers.ARROW_COOLDOWN || Time.time < lastArrowOut[outputDir]) {
                            lastArrowOut[outputDir] = Time.time;
                            TransportLayers.spawnArrowOut(x, y, outputDir, Color.white);
                        }
                        storedItem = null;
                        items.clear();
                        canAccept = true;  // 输出后允许接受新物品
                        timer = 0;
                    }
                } else {
                    timer++;
                }
            }
            // 没有物品时：公平轮询 3 个输入方向，空等 IDLE_SKIP_TICKS 帧后自动切换，绝不锁死 canAccept
            else {
                canAccept = true;
                int outputDir = Mathf.mod(rotation, 4);
                if (nextInputDir == outputDir) {
                    nextInputDir = nextValidInputDir(nextInputDir);
                    timer = 0;
                } else {
                    timer++;
                    if (timer >= IDLE_SKIP_TICKS) {
                        nextInputDir = nextValidInputDir(nextInputDir);
                        timer = 0;
                    }
                }
            }
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.i(nextInputDir);
            write.s(storedItem == null ? -1 : storedItem.id);
            write.i(timer);
            write.bool(canAccept);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            nextInputDir = read.i();
            int id = read.s();
            storedItem = id == -1 ? null : Vars.content.item(id);
            timer = read.i();
            canAccept = read.bool();
            if (storedItem != null) {
                if (items.get(storedItem) == 0) {
                    items.add(storedItem, 1);
                }
            } else {
                canAccept = true; // 兼容旧存档：空载时解除可能残留的死锁标记
            }
        }
    }
}