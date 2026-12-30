package endfieldindustrylib.EFworld.blocks.AICTransport;

import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.util.Eachable;
import arc.util.Tmp;
import mindustry.entities.units.BuildPlan;
import mindustry.graphics.Layer;
import mindustry.graphics.MultiPacker;
import mindustry.type.Category;
import mindustry.type.ItemStack;
import mindustry.world.blocks.distribution.Conveyor;
import mindustry.world.meta.BlockGroup;
import mindustry.type.Item;
import mindustry.gen.Building;
import arc.util.io.*;
import mindustry.Vars;

public class ItemControlPort extends Conveyor {
    public TextureRegion cellRegion;
    public TextureRegion[] selectRegions = new TextureRegion[2];

    public ItemControlPort(String name) {
        super(name);
        speed = 0.008f;
        configurable = true;
        health = 60;
        size = 1;
        itemCapacity = 1;
        noSideBlend = true; // 禁止侧面输入
        group = BlockGroup.transportation;
        category = Category.distribution;
        requirements(Category.distribution, ItemStack.with());
    }

    @Override
    public void load() {
        super.load();
        cellRegion = TransportLayers.opt(name + "-cell");
        selectRegions[0] = TransportLayers.opt(name + "-select-0");
        selectRegions[1] = TransportLayers.opt(name + "-select-1");
    }

    @Override
    public TextureRegion[] icons() {
        return cellRegion != null ? new TextureRegion[]{region, cellRegion} : new TextureRegion[]{region};
    }

    @Override
    public void createIcons(MultiPacker packer) {
        super.createIcons(packer);
        TransportLayers.createCompositeIcon(packer, "block-" + name + "-full", null, null, region, cellRegion, selectRegions[0]);
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list) {
        TransportLayers.draw(null, null, region, cellRegion, plan.drawx(), plan.drawy(), plan.rotation * 90f, TransportLayers.planTeamColor());
    }

    @Override
    public void drawOverlay(float x, float y, int rotation) {
        TransportLayers.select(selectRegions[Mathf.mod(rotation, 2)], x, y, 0f);
    }

    @Override
    public void init() {
        super.init();
        config(Item.class, (ItemControlPortBuild tile, Item item) -> tile.allowedItem = item);
    }

    public class ItemControlPortBuild extends ConveyorBuild {
        public Item allowedItem;

        @Override
        public void draw() {
            Draw.z(Layer.block - 0.2f);
            TransportLayers.draw(null, null, region, cellRegion, x, y, drawrot(), team.color);

            Draw.z(Layer.block - 0.1f);
            float layer = Layer.block - 0.1f, wwidth = Vars.world.unitWidth(), wheight = Vars.world.unitHeight(), scaling = 0.01f;
            for (int i = 0; i < len; i++) {
                Item item = ids[i];
                Tmp.v1.trns(rotation * 90, Vars.tilesize, 0);
                Tmp.v2.trns(rotation * 90, -Vars.tilesize / 2f, xs[i] * Vars.tilesize / 2f);
                float ix = x + Tmp.v1.x * ys[i] + Tmp.v2.x;
                float iy = y + Tmp.v1.y * ys[i] + Tmp.v2.y;
                Draw.z(layer + (ix / wwidth + iy / wheight) * scaling);
                Draw.rect(item.fullIcon, ix, iy, Vars.itemSize, Vars.itemSize);
            }
        }

        @Override
        public boolean acceptItem(Building source, Item item) {
            if (allowedItem != null && item != allowedItem) return false;
            return super.acceptItem(source, item);
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.s(allowedItem == null ? -1 : allowedItem.id);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            int id = read.s();
            allowedItem = id == -1 ? null : Vars.content.item(id);
        }
    }
}