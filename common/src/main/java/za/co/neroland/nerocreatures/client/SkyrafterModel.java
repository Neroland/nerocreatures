package za.co.neroland.nerocreatures.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/** Skyrafter: a whale of the air. A plain block shape; the generated model from {@code art/models/skyrafter.json} replaces this class. */
public class SkyrafterModel extends CreatureModel {

    public static final CreatureArt ART = new CreatureArt("skyrafter", false, 2.0F, 5.0F, true, false,
            CreatureArt.Variants.NONE, new CreatureArt.Cull(14.0F, 10.0F, 8.0F));

    public SkyrafterModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-16.0F, -12.0F, -40.0F, 32.0F, 28.0F, 80.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 512, 512);
    }
}
