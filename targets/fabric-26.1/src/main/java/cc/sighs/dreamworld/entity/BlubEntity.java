package cc.sighs.dreamworld.entity;

import cc.sighs.dreamworld.DWObjects;
import cc.sighs.dreamworld.dream.DreamEntities;
import cc.sighs.dreamworld.dream.DreamManager;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Blub, the jelly rabbit: the only creature found in the dream world. It cannot be attacked, it
 * produces dream clay from time to time the way a chicken lays eggs, and it now and then lies down to
 * rest.
 *
 * <p>It must only be created through its spawn egg or by the dream side code, there is no natural
 * spawn placement for it. The blubs that {@code DreamMobs} spawns belong to the dream layer and are
 * never sent to a client that is not dreaming; one created by a command or a spawn egg is an
 * ordinary creature and is shown to everyone.</p>
 *
 * <p>A wild blub can be tamed with dream tea. A tamed blub follows its owner by default and travels
 * with them across the dream mirror; an empty hand cycles its order between follow, idle and patrol,
 * and a dye recolours it.</p>
 */
public class BlubEntity extends Rabbit {
    /** Shortest delay between two dream clay drops. */
    public static final int CLAY_DELAY_MIN = 20 * 60 * 4;
    /** Longest delay between two dream clay drops. */
    public static final int CLAY_DELAY_MAX = 20 * 60 * 6;
    /** Shortest stretch of standing still before the blub lies down. */
    private static final int REST_DELAY_MIN = 20 * 8;
    /** Longest stretch of standing still before the blub lies down. */
    private static final int REST_DELAY_MAX = 20 * 20;
    /** Shortest time spent lying down. */
    private static final int REST_TIME_MIN = 20 * 10;
    /** Longest time spent lying down. */
    private static final int REST_TIME_MAX = 20 * 25;

    private static final String TAG_DREAM_ONLY = "DreamOnly";
    private static final String TAG_TAMED = "Tamed";
    private static final String TAG_OWNER = "Owner";
    private static final String TAG_STATE = "State";
    private static final String TAG_PATROL_CENTER = "PatrolCenter";
    private static final String TAG_COLOR = "Color";
    private static final String TAG_STORED_MOB = "StoredMob";
    private static final String TAG_STORED_MOB_TYPE = "StoredMobType";
    private static final String TAG_STORED_MOB_SCALE = "StoredMobScale";
    /** Size of a baby relative to an adult. */
    private static final float BABY_SCALE = 0.5F;

    private static final EntityDataAccessor<Boolean> DATA_RESTING =
            SynchedEntityData.defineId(BlubEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_DREAM_ONLY =
            SynchedEntityData.defineId(BlubEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_TAMED =
            SynchedEntityData.defineId(BlubEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_COLOR =
            SynchedEntityData.defineId(BlubEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_STORED =
            SynchedEntityData.defineId(BlubEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_CONTENTS =
            SynchedEntityData.defineId(BlubEntity.class, EntityDataSerializers.ITEM_STACK);

    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(BlubEntity.class, EntityDataSerializers.FLOAT);

    private int clayDelay = -1;
    /** Ticks spent standing still since the last walk. */
    private int stillTicks;
    /** Ticks the blub still wants to stay down. */
    private int restTicks;
    /** Random delay the next rest starts after. */
    private int nextRestDelay = -1;
    /** Previous tick's position, used to tell real movement from the AI asking for it. */
    private double lastX;
    private double lastZ;
    private boolean hasLastPos;
    @Nullable
    private UUID ownerId;
    /** Order of a tamed blub; wild blubs ignore it. */
    private BlubState state = BlubState.FOLLOW;
    private static final EntityDataAccessor<Byte> DATA_ORDER =
            SynchedEntityData.defineId(BlubEntity.class, EntityDataSerializers.BYTE);
    @Nullable
    private BlockPos patrolCenter;
    /** Save data of the sleeping creature currently held, or {@code null}. */
    @Nullable
    private CompoundTag storedMob;
    /** Registry id of {@link #storedMob}. */
    @Nullable
    private String storedMobType;
    /** Adult body scale that fits the stored creature, one size larger. */
    private float storedMobScale = 1.0F;
    /** Previous baby flag, used to rescale when the child grows up. */
    private boolean wasBaby;

    public BlubEntity(EntityType<? extends BlubEntity> type, Level level) {
        super(type, level);
        // Dream blubs are the only dream creatures, they must not despawn on their own.
        setPersistenceRequired();
        this.wasBaby = isBaby();
    }

    /**
     * A full block of step height supports both wild hopping and tamed walking.
     */
    public static AttributeSupplier dreamAttributes() {
        return Rabbit.createAttributes()
                .add(Attributes.STEP_HEIGHT, 1.0)
                .build();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RESTING, false);
        builder.define(DATA_DREAM_ONLY, false);
        builder.define(DATA_TAMED, false);
        builder.define(DATA_ORDER, (byte) BlubState.FOLLOW.ordinal());
        builder.define(DATA_COLOR, (byte) DyeColor.LIGHT_BLUE.getId());
        builder.define(DATA_STORED, false);
        builder.define(DATA_SCALE, 1.0F);
        builder.define(DATA_CONTENTS, ItemStack.EMPTY);
    }

    /**
     * The blub's own call, in place of the vanilla rabbit squeak.
     *
     * <p>A resting blub stays quiet: it is lying down with its eyes closed, and an ambient sound
     * coming out of it every half minute is what made the old rabbit feel mechanical.</p>
     */
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isDown() ? null : DWObjects.BLUB_AMBIENT.get();
    }

    /**
     * Goals of a tamed companion.
     *
     * <p>The vanilla rabbit goal set is deliberately not reused: its player-avoidance goal would
     * make a pet flee its own owner, and its random stroll would ignore both the follow order and
     * the patrol center. Breeding and its parent-following child behaviour are kept because they do
     * not conflict with either order.</p>
     */
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new BlubBreedGoal(this));
        this.goalSelector.addGoal(3, new BlubTeaGoal(this));
        this.goalSelector.addGoal(4, new BlubFollowOwnerGoal(this));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1D));
        this.goalSelector.addGoal(5, new BlubPatrolGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    /** {@return whether the blub is currently lying down} */
    public boolean isResting() {
        return this.entityData.get(DATA_RESTING);
    }

    /**
     * {@return whether the blub is down and therefore must not move at all}
     *
     * <p>Two states put it on the ground: its own rest timer, and the sleeping pose an intrusion copy
     * is created with. The model draws both as lying, so both have to be pinned - a body that is
     * drawn flat but still walks, hops or gets shoved reads as a bug no matter which flag caused
     * it.</p>
     */
    public boolean isDown() {
        return isResting() || getPose() == Pose.SLEEPING;
    }

    /** {@return whether a tamed blub was told to stay} */
    private boolean isIdle() {
        return isTamed() && this.state == BlubState.IDLE;
    }

    /** {@return whether this blub belongs to the dream layer} */
    public boolean isDreamOnly() {
        return this.entityData.get(DATA_DREAM_ONLY);
    }

    /** Marks the blub as a creature of the dream layer; only those are hidden from awake players. */
    public void setDreamOnly(boolean dreamOnly) {
        this.entityData.set(DATA_DREAM_ONLY, dreamOnly);
    }

    /** {@return whether the blub has been tamed} */
    public boolean isTamed() {
        return this.entityData.get(DATA_TAMED);
    }

    private net.minecraft.world.entity.ai.control.MoveControl wildMoveControl;
    private net.minecraft.world.entity.ai.control.MoveControl walkingMoveControl;

    public void setTamed(boolean tamed) {
        this.entityData.set(DATA_TAMED, tamed);
        if (wildMoveControl == null) {
            wildMoveControl = this.moveControl;
            walkingMoveControl = new net.minecraft.world.entity.ai.control.MoveControl(this);
        }
        this.moveControl = tamed ? walkingMoveControl : wildMoveControl;
        setJumping(false);
    }

    @Override
    public void customServerAiStep(ServerLevel level) {
        if (!isTamed()) {
            super.customServerAiStep(level);
        }
    }

    /** {@return the UUID of the taming player, or {@code null} for a wild blub} */
    @Nullable
    public UUID getOwnerId() {
        return this.ownerId;
    }

    /** {@return the online owner, or {@code null} when it is offline or no longer present} */
    @Nullable
    public Player getOwner() {
        return this.ownerId == null ? null : level().getPlayerByUUID(this.ownerId);
    }

    /** {@return the level this blub stands in} */
    public Level getWorld() {
        return level();
    }

    /** {@return whether the player stands in the same level as this blub} */
    public boolean isInSameLevelAs(Player player) {
        return level() == player.level();
    }

    /** {@return whether the player tamed this blub} */
    public boolean isOwnedBy(Player player) {
        return this.ownerId != null && player.getUUID().equals(this.ownerId);
    }

    /** {@return the current order; wild blubs always report {@link BlubState#FOLLOW}} */
    public BlubState getState() {
        return BlubState.values()[this.entityData.get(DATA_ORDER)];
    }

    /**
     * Applies an order.
     *
     * <p>Stopping the navigation and the current motion is what makes a switch to idle visible
     * immediately; the goals themselves are never removed, they simply stop matching. Entering
     * patrol records the current position as the fixed center of the patrol area.</p>
     */
    public void setState(BlubState state) {
        this.state = state;
        this.entityData.set(DATA_ORDER, (byte) state.ordinal());
        if (state == BlubState.PATROL) {
            this.patrolCenter = blockPosition();
        }
        if (state != BlubState.IDLE && isResting()) {
            setResting(false);
            this.stillTicks = 0;
        }
        if (!level().isClientSide()) {
            getNavigation().stop();
            holdStill();
        }
    }

    /** {@return the center of the patrol area, or {@code null} when none was recorded} */
    @Nullable
    public BlockPos getPatrolCenter() {
        return this.patrolCenter;
    }

    /** {@return the current dye colour; light blue is the original texture} */
    public DyeColor getColor() {
        return DyeColor.byId(this.entityData.get(DATA_COLOR));
    }

    public void setColor(DyeColor color) {
        this.entityData.set(DATA_COLOR, (byte) color.getId());
    }

    /** {@return whether a swallowed creature is currently held} */
    public boolean hasStoredMob() {
        return this.entityData.get(DATA_STORED);
    }

    /** {@return the current body scale, including baby and swallowed-creature size} */
    public float getModelScale() {
        return this.entityData.get(DATA_SCALE);
    }

    /**
     * Swallows a sleeping creature.
     *
     * <p>Only a tamed adult that is not already carrying something can take a creature, and only
     * from its own layer: a real blub must not pull a dream copy out of the mirror. The creature is
     * removed from the world without loot or experience and kept as save data until released.</p>
     */
    public boolean swallow(Mob target) {
        if (level().isClientSide() || isBaby() || this.storedMob != null
                || !target.isAlive()
                || (!target.isSleeping() && target.getPose() != Pose.SLEEPING)
                || DreamEntities.isDreamOnly(target) != isDreamOnly()) {
            return false;
        }
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                level().registryAccess());
        target.saveWithoutId(output);
        this.storedMob = output.buildResult();
        this.storedMobType = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        this.storedMobScale = storedMobScaleFor(target);
        target.discard();
        this.entityData.set(DATA_STORED, true);
        updateScale();
        return true;
    }

    /**
     * Releases the held creature next to the blub.
     *
     * <p>Only the owner may do this, and a child cannot release its inherited creature until it has
     * grown up.</p>
     */
    public boolean releaseStored(Player player) {
        if (level().isClientSide() || isBaby() || !isOwnedBy(player)
                || this.storedMob == null || this.storedMobType == null) {
            return false;
        }
        Entity entity = createStoredMob();
        if (entity == null) {
            return false;
        }
        BlockPos pos = releasePos();
        entity.snapTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, getYRot(), 0.0F);
        DreamEntities.setDreamOnly(entity, isDreamOnly());
        if (!level().addFreshEntity(entity)) {
            entity.discard();
            return false;
        }
        this.storedMob = null;
        this.storedMobType = null;
        this.storedMobScale = 1.0F;
        this.entityData.set(DATA_STORED, false);
        updateScale();
        return true;
    }

    @Nullable
    private Entity createStoredMob() {
        if (this.storedMob == null || this.storedMobType == null) {
            return null;
        }
        EntityType<?> type = EntityType.byString(this.storedMobType).orElse(null);
        if (type == null) {
            return null;
        }
        Entity entity = type.create(level(), EntitySpawnReason.MOB_SUMMONED);
        if (entity == null) {
            return null;
        }
        entity.load(TagValueInput.create(ProblemReporter.DISCARDING, level().registryAccess(),
                this.storedMob));
        return entity;
    }

    /** Adult scale that makes the body one size larger than the swallowed creature. */
    private float storedMobScaleFor(Mob target) {
        float baseWidth = Math.max(0.1F, getDimensions(Pose.STANDING).width());
        float baseHeight = Math.max(0.1F, getDimensions(Pose.STANDING).height());
        float scale = Math.max(1.0F, Math.max(
                target.getDimensions(Pose.STANDING).width() / baseWidth,
                target.getDimensions(Pose.STANDING).height() / baseHeight) * 1.15F);
        return scale;
    }

    private BlockPos releasePos() {
        for (int attempt = 0; attempt < 12; attempt++) {
            BlockPos pos = blockPosition().offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            if (isFree(pos) && isFree(pos.above())) {
                return pos;
            }
        }
        return blockPosition();
    }

    private boolean isFree(BlockPos pos) {
        return level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty();
    }

    /** Recomputes the shared size from baby age and the swallowed creature. */
    public CompoundTag getStoredMobRenderData() {
        var data = this.entityData.get(DATA_CONTENTS).get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    @Override
    public void setAge(int age) {
        boolean baby = isBaby();
        super.setAge(age);
        if (baby != isBaby()) {
            updateScale();
        }
    }

    @Override
    protected net.minecraft.world.entity.EntityDimensions getDefaultDimensions(Pose pose) {
        float scale = this.entityData == null ? getAgeScale() : getModelScale();
        return super.getDefaultDimensions(pose).scale(scale / (getAgeScale() * getScale()));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SCALE.equals(key)) {
            refreshDimensions();
        }
    }

    private void updateScale() {
        CompoundTag contents = new CompoundTag();
        if (this.storedMob != null && this.storedMobType != null) {
            contents = this.storedMob.copy();
            contents.putString("id", this.storedMobType);
        }
        ItemStack renderData = contents.isEmpty() ? ItemStack.EMPTY : new ItemStack(net.minecraft.world.item.Items.PAPER);
        if (!renderData.isEmpty()) {
            renderData.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                    net.minecraft.world.item.component.CustomData.of(contents));
        }
        this.entityData.set(DATA_CONTENTS, renderData);
        float scale = (isBaby() ? BABY_SCALE : 1.0F)
                * (this.storedMob != null ? this.storedMobScale : 1.0F);
        this.entityData.set(DATA_SCALE, scale);
        AttributeInstance attribute = getAttribute(Attributes.SCALE);
        if (attribute != null) {
            attribute.setBaseValue(this.storedMob != null ? this.storedMobScale : 1.0F);
        }
        refreshDimensions();
    }

    /**
     * Tames a wild blub with dream tea, colours it with a dye, or cycles its order with an empty
     * hand. Ownership is enforced server-side; the client only predicts the arm swing.
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(DWObjects.DREAM_TEA.get())) {
            return isTamed() ? feedTea(player, stack) : tame(player, stack);
        }
        if (stack.getItem() instanceof DyeItem) {
            DyeColor color = stack.get(DataComponents.DYE);
            if (color != null) {
                return recolor(player, stack, color);
            }
        }
        if (stack.isEmpty() && isTamed()) {
            return cycleOrder(player);
        }
        return InteractionResult.PASS;
    }

    private InteractionResult tame(Player player, ItemStack stack) {
        if (isTamed()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide()) {
            setTamed(true);
            this.ownerId = player.getUUID();
            setState(BlubState.FOLLOW);
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            level().broadcastEntityEvent(this, (byte) 18);
        }
        return success();
    }

    /** Dream tea is also the breeding food of a tamed blub. */
    private InteractionResult feedTea(Player player, ItemStack stack) {
        if (isBaby() || isInLove()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide()) {
            setInLove(player);
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            level().broadcastEntityEvent(this, (byte) 18);
        }
        return success();
    }

    private InteractionResult recolor(Player player, ItemStack stack, DyeColor color) {
        if (getColor() == color) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide()) {
            setColor(color);
            if (!player.isCreative()) {
                stack.shrink(1);
            }
        }
        return success();
    }

    private InteractionResult cycleOrder(Player player) {
        if (!level().isClientSide()) {
            if (!isOwnedBy(player)) {
                return InteractionResult.PASS;
            }
            BlubState next = this.state.next();
            setState(next);
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendOverlayMessage(Component.translatable(next.messageKey()));
            }
        }
        return success();
    }

    private InteractionResult success() {
        return level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    private void setResting(boolean resting) {
        if (isResting() == resting) {
            return;
        }
        this.entityData.set(DATA_RESTING, resting);
        if (level().isClientSide()) {
            return;
        }
        if (resting) {
            // No AI flag: {@link #aiStep()} is skipped while down, which already drops the goals, the
            // move control, the jump control and the travel step in one go. Shutting the AI down for
            // real would also disable everything else that keys off it - despawn checks, and the
            // state that gets written to NBT - which a nap has no business touching.
            holdStill();
        }
    }

    /**
     * Cancels everything a downed blub could move with.
     *
     * <p>Movement input, the jump flag, a running path and any leftover velocity are cleared together,
     * because each of them alone is enough to move the body: the AI can ask for a hop without any
     * input, and an entity that was pushed carries that push into its next tick.</p>
     */
    private void holdStill() {
        this.jumping = false;
        this.xxa = 0.0F;
        this.zza = 0.0F;
        setJumping(false);
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        if (this.wasBaby != isBaby()) {
            this.wasBaby = isBaby();
            updateScale();
        }
        if (isDown()) {
            // A resting blub still lays clay; only movement is off.
            holdStill();
            tickClay();
            if (isResting() && (BlubTeaGoal.findHolder(this) != null || --this.restTicks <= 0)) {
                setResting(false);
                this.stillTicks = 0;
                this.nextRestDelay = nextRestDelay();
            }
            return;
        }
        boolean moved = hasLastPos && horizontalMoved();
        this.lastX = getX();
        this.lastZ = getZ();
        this.hasLastPos = true;
        tickClay();
        tickRest(moved);
    }

    /** {@return whether the blub actually changed position this tick, ignoring vertical motion} */
    private boolean horizontalMoved() {
        double dx = getX() - this.lastX;
        double dz = getZ() - this.lastZ;
        return dx * dx + dz * dz > 1.0E-4;
    }

    /**
     * A downed blub does not walk anywhere.
     *
     * <p>Zeroing the delta after {@code super.tick()} would be too late, the body has already been
     * moved by then; cutting the movement input here is what actually pins it to the ground while it
     * lies down.</p>
     */
    @Override
    public void travel(Vec3 input) {
        super.travel(isDown() ? Vec3.ZERO : input);
    }

    /**
     * A downed blub does not hop either.
     *
     * <p>Rabbit AI starts a jump whenever its move control wants to go somewhere, and that impulse is
     * applied in {@code aiStep} before {@code travel}, so cutting the travel input alone would leave
     * it bouncing on the spot.</p>
     */
    @Override
    public void jumpFromGround() {
        if (isDown()) {
            setJumping(false);
            return;
        }
        super.jumpFromGround();
    }

    /** A resting or idle blub must not be shoved around by players or other mobs. */
    @Override
    public boolean isPushable() {
        return !isDown() && !isIdle() && super.isPushable();
    }

    /** The other half of push immunity: a push is a velocity write, so it is refused here too. */
    @Override
    public void push(double x, double y, double z) {
        if (isDown() || isIdle()) {
            return;
        }
        super.push(x, y, z);
    }

    private void tickClay() {
        if (this.clayDelay < 0) {
            this.clayDelay = nextClayDelay();
        }
        if (--this.clayDelay <= 0) {
            if (level() instanceof ServerLevel server) {
                DreamClayEntity.spawnNear(server, position().add(0.0D, 0.4D, 0.0D), isDreamOnly());
            }
            this.clayDelay = nextClayDelay();
        }
    }

    /**
     * A downed blub runs no AI step at all, and an idle one stands its ground once it has landed.
     *
     * <p>{@code aiStep} is where the goals, the move control, the jump control, gravity and
     * {@code travel} all live - and the jump impulse is applied there, before {@code travel} ever
     * sees the input. Cutting the input alone left the blub hopping on the spot, so the whole step is
     * skipped while it lies down. The pose is synced separately, so the client keeps drawing it lying
     * down.</p>
     */
    @Override
    public void aiStep() {
        if (isDown() || (isIdle() && onGround())) {
            holdStill();
            return;
        }
        super.aiStep();
    }

    /**
     * Idle blubs lie down after a while and get back up when the timer runs out.
     *
     * <p>The state is synced so the client can play the matching animation, and the blub itself is
     * held in place while down: navigation is dropped, AI and its physics step are skipped, and the
     * motion is zeroed, which is what the {@code LIE_DOWN} / {@code LYING} / {@code GET_UP} clips are
     * drawn for. The timer itself is run by {@link #tick()}, together with the hold.</p>
     *
     * <p>Idleness is measured on the position, not on the navigation state: the AI keeps trying to
     * path while the blub is held down, so a navigation check would end the rest immediately. A blub
     * in the air never starts resting, because a skipped AI step also skips gravity. A tamed blub
     * only naps on the idle order; a follower or patroller stays on its feet.</p>
     */
    private void tickRest(boolean moved) {
        if (moved || !onGround()) {
            this.stillTicks = 0;
            return;
        }
        if (isTamed() && this.state != BlubState.IDLE) {
            this.stillTicks = 0;
            return;
        }
        if (this.nextRestDelay < 0) {
            this.nextRestDelay = nextRestDelay();
        }
        if (++this.stillTicks < this.nextRestDelay) {
            return;
        }
        setResting(true);
        this.restTicks = REST_TIME_MIN + random.nextInt(REST_TIME_MAX - REST_TIME_MIN + 1);
        this.stillTicks = 0;
    }

    private int nextRestDelay() {
        return REST_DELAY_MIN + random.nextInt(REST_DELAY_MAX - REST_DELAY_MIN + 1);
    }

    private int nextClayDelay() {
        return CLAY_DELAY_MIN + random.nextInt(CLAY_DELAY_MAX - CLAY_DELAY_MIN + 1);
    }

    @Override
    public Rabbit getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        BlubEntity child = DWObjects.BLUB.get().create(level, EntitySpawnReason.BREEDING);
        if (child == null) {
            return null;
        }
        child.setColor(getColor());
        // A child of a dream blub belongs to the dream layer too, or it would leak into reality.
        if (isDreamOnly()) {
            child.setDreamOnly(true);
            DreamEntities.setDreamOnly(child, true);
        }
        if (isTamed() && this.ownerId != null) {
            child.setTamed(true);
            child.ownerId = this.ownerId;
            child.state = BlubState.FOLLOW;
        }
        if (otherParent instanceof BlubEntity other
                && hasStoredMob() && other.hasStoredMob()
                && this.storedMob != null
                && this.storedMobType != null
                && this.storedMobType.equals(other.storedMobType)) {
            // Both parents carry the same kind of sleeping creature: the child inherits one.
            child.storedMob = this.storedMob.copy();
            child.storedMobType = this.storedMobType;
            child.storedMobScale = Math.max(this.storedMobScale, other.storedMobScale);
            child.entityData.set(DATA_STORED, true);
        }
        child.setBaby(true);
        child.updateScale();
        return child;
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return true;
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        setDreamOnly(tag.getBooleanOr(TAG_DREAM_ONLY, false));
        setTamed(tag.getBooleanOr(TAG_TAMED, false));
        this.ownerId = parseUuid(tag.getStringOr(TAG_OWNER, ""));
        this.state = BlubState.byName(tag.getStringOr(TAG_STATE, BlubState.FOLLOW.name()));
        this.entityData.set(DATA_ORDER, (byte) this.state.ordinal());
        long center = tag.getLongOr(TAG_PATROL_CENTER, Long.MIN_VALUE);
        this.patrolCenter = center == Long.MIN_VALUE ? null : BlockPos.of(center);
        setColor(DyeColor.byId(tag.getByteOr(TAG_COLOR, (byte) DyeColor.LIGHT_BLUE.getId())));
        this.storedMob = tag.read(TAG_STORED_MOB, CompoundTag.CODEC).orElse(null);
        this.storedMobType = tag.getStringOr(TAG_STORED_MOB_TYPE, "");
        this.storedMobScale = tag.getFloatOr(TAG_STORED_MOB_SCALE, 1.0F);
        this.entityData.set(DATA_STORED, this.storedMob != null);
        updateScale();
    }

    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(TAG_DREAM_ONLY, isDreamOnly());
        tag.putBoolean(TAG_TAMED, isTamed());
        tag.putString(TAG_OWNER, this.ownerId == null ? "" : this.ownerId.toString());
        tag.putString(TAG_STATE, this.state.name());
        if (this.patrolCenter != null) {
            tag.putLong(TAG_PATROL_CENTER, this.patrolCenter.asLong());
        }
        tag.putByte(TAG_COLOR, (byte) getColor().getId());
        if (this.storedMob != null) {
            tag.store(TAG_STORED_MOB, CompoundTag.CODEC, this.storedMob.copy());
        }
        if (this.storedMobType != null) {
            tag.putString(TAG_STORED_MOB_TYPE, this.storedMobType);
        }
        tag.putFloat(TAG_STORED_MOB_SCALE, this.storedMobScale);
    }

    @Nullable
    private static UUID parseUuid(String value) {
        if (value.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    /**
     * Server-side tracking gate. Only a blub that belongs to the dream layer is restricted to
     * dreaming players; a summoned one is an ordinary creature and reaches every client. Returning
     * false also takes a dream blub out of the tracking set of a player who just woke up, which is
     * what sends them the removal packet.
     */
    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return !isDreamOnly() || DreamManager.isDreaming(player);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }
}
