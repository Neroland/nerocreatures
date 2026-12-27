package za.co.neroland.nerocreatures.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/** Mountainback: a walking hill. A plain block shape; the generated model from {@code art/models/mountainback.json} replaces this class. */
public class MountainbackModel extends CreatureModel {

    public static final CreatureArt ART = new CreatureArt("mountainback", false, 2.0F, 4.5F, true, false,
            CreatureArt.Variants.NONE, new CreatureArt.Cull(10.0F, 12.0F, 1.0F));

    public MountainbackModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-28.0F, -30.0F, -36.0F, 56.0F, 40.0F, 72.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 512, 512);
    }
}
