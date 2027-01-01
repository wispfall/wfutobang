package com.mc.wfutobang.reversed;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrappedChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

/**
 * 「倒转」内容：ID 后缀、中英文名全部倒转，贴图反色。
 * 功能照搬原版：复制原版同名物品的数据组件、用原版方块/物品类，并在交互时委托给原版同名物品。
 * 由 build_reversed_pack.py 生成，请勿手改。
 */
@Mod("wfutobang")
public final class ReversedContent {

    public static final String MODID = "wfutobang";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    /** {{ID, 中文名, 英文名, B=方块物品 / I=纯物品 / b=无物品的方块}} */
    private static final String[][] DATA = {
        {"taob_aicaca", "船木欢合金", "taoB aicacA", "I"},
        {"nottub_aicaca", "钮按木欢合金", "nottuB aicacA", "B"},
        {"taob_tsehc_aicaca", "船输运木欢合金", "tsehC htiw taoB aicacA", "I"},
        {"rood_aicaca", "门木欢合金", "rooD aicacA", "B"},
        {"ecnef_aicaca", "栏栅木欢合金", "ecneF aicacA", "B"},
        {"etag_ecnef_aicaca", "门栏栅木欢合金", "etaG ecneF aicacA", "B"},
        {"ngis_gnignah_aicaca", "牌示告木欢合金式挂悬", "ngiS gnignaH aicacA", "B"},
        {"sevael_aicaca", "叶树欢合金", "sevaeL aicacA", "B"},
        {"gol_aicaca", "木原欢合金", "goL aicacA", "B"},
        {"sknalp_aicaca", "板木欢合金", "sknalP aicacA", "B"},
        {"etalp_erusserp_aicaca", "板力压木欢合金", "etalP erusserP aicacA", "B"},
        {"gnilpas_aicaca", "苗树欢合金", "gnilpaS aicacA", "B"},
        {"flehs_aicaca", "架示展木欢合金", "flehS aicacA", "B"},
        {"ngis_aicaca", "牌示告木欢合金", "ngiS aicacA", "B"},
        {"bals_aicaca", "阶台木欢合金", "balS aicacA", "B"},
        {"roodpart_aicaca", "门板活木欢合金", "roodparT aicacA", "B"},
        {"doow_aicaca", "木欢合金", "dooW aicacA", "B"},
        {"liar_rotavitca", "轨铁活激", "liaR rotavitcA", "B"},
        {"muilla", "葱球绒", "muillA", "B"},
        {"kcolb_tsyhtema", "块晶水紫", "tsyhtemA fo kcolB", "B"},
        {"retsulc_tsyhtema", "簇晶水紫", "retsulC tsyhtemA", "B"},
        {"drahs_tsyhtema", "片碎晶水紫", "drahS tsyhtemA", "I"},
        {"etisedna", "岩山安", "etisednA", "B"},
        {"drehs_yrettop_relgna", "片陶样纹钓垂", "drehS yrettoP relgnA", "I"},
        {"livna", "砧铁", "livnA", "B"},
        {"elppa", "果苹", "elppA", "I"},
        {"drehs_yrettop_rehcra", "片陶样纹箭弓", "drehS yrettoP rehcrA", "I"},
        {"etucs_ollidamra", "甲鳞狳犰", "etucS ollidamrA", "I"},
        {"dnats_romra", "架甲盔", "dnatS romrA", "I"},
        {"drehs_yrettop_pu_smra", "片陶样纹臂举", "drehS yrettoP pU smrA", "I"},
        {"worra", "箭", "worrA", "I"},
        {"tekcub_ltoloxa", "桶螈西美", "ltoloxA fo tekcuB", "I"},
        {"aelaza", "丛花鹃杜", "aelazA", "B"},
        {"sevael_aelaza", "叶树鹃杜", "sevaeL aelazA", "B"},
        {"teulb_eruza", "草耳美花蓝", "teulB eruzA", "B"},
        {"otatop_dekab", "薯铃马烤", "otatoP dekaB", "I"},
        {"oobmab", "子竹", "oobmaB", "B"},
        {"kcolb_oobmab", "块竹", "oobmaB fo kcolB", "B"},
        {"nottub_oobmab", "钮按竹", "nottuB oobmaB", "B"},
        {"tfar_tsehc_oobmab", "筏竹输运", "tsehC htiw tfaR oobmaB", "I"},
        {"rood_oobmab", "门竹", "rooD oobmaB", "B"},
        {"ecnef_oobmab", "栏栅竹", "ecneF oobmaB", "B"},
        {"etag_ecnef_oobmab", "门栏栅竹", "etaG ecneF oobmaB", "B"},
        {"ngis_gnignah_oobmab", "牌示告竹式挂悬", "ngiS gnignaH oobmaB", "B"},
        {"sknalp_oobmab", "板竹", "sknalP oobmaB", "B"},
        {"etalp_erusserp_oobmab", "板力压竹", "etalP erusserP oobmaB", "B"},
        {"tfar_oobmab", "筏竹", "tfaR oobmaB", "I"},
        {"flehs_oobmab", "架示展竹", "flehS oobmaB", "B"},
        {"ngis_oobmab", "牌示告竹", "ngiS oobmaB", "B"},
        {"bals_oobmab", "阶台竹", "balS oobmaB", "B"},
        {"roodpart_oobmab", "门板活竹", "roodparT oobmaB", "B"},
        {"lerrab", "桶木", "lerraB", "B"},
        {"kcordeb", "岩基", "kcordeB", "B"},
        {"tsen_eeb", "巢蜂", "tseN eeB", "B"},
        {"feeb", "肉牛生", "feeB waR", "I"},
        {"eviheeb", "箱蜂", "eviheeB", "B"},
        {"toorteeb", "根菜甜", "toorteeB", "I"},
        {"sdees_toorteeb", "子种菜甜", "sdeeS toorteeB", "I"},
        {"puos_toorteeb", "汤菜甜", "puoS toorteeB", "I"},
        {"lleb", "钟", "lleB", "B"},
        {"faelpird_gib", "叶滴垂型大", "faelpirD giB", "B"},
        {"taob_hcrib", "船木桦白", "taoB hcriB", "I"},
        {"nottub_hcrib", "钮按木桦白", "nottuB hcriB", "B"},
        {"taob_tsehc_hcrib", "船输运木桦白", "tsehC htiw taoB hcriB", "I"},
        {"rood_hcrib", "门木桦白", "rooD hcriB", "B"},
        {"ecnef_hcrib", "栏栅木桦白", "ecneF hcriB", "B"},
        {"etag_ecnef_hcrib", "门栏栅木桦白", "etaG ecneF hcriB", "B"},
        {"ngis_gnignah_hcrib", "牌示告木桦白式挂悬", "ngiS gnignaH hcriB", "B"},
        {"sevael_hcrib", "叶树桦白", "sevaeL hcriB", "B"},
        {"gol_hcrib", "木原桦白", "goL hcriB", "B"},
        {"sknalp_hcrib", "板木桦白", "sknalP hcriB", "B"},
        {"etalp_erusserp_hcrib", "板力压木桦白", "etalP erusserP hcriB", "B"},
        {"gnilpas_hcrib", "苗树桦白", "gnilpaS hcriB", "B"},
        {"flehs_hcrib", "架示展木桦白", "flehS hcriB", "B"},
        {"ngis_hcrib", "牌示告木桦白", "ngiS hcriB", "B"},
        {"bals_hcrib", "阶台木桦白", "balS hcriB", "B"},
        {"roodpart_hcrib", "门板活木桦白", "roodparT hcriB", "B"},
        {"doow_hcrib", "木桦白", "dooW hcriB", "B"},
        {"rennab_kcalb", "帜旗色黑", "rennaB kcalB", "B"},
        {"deb_kcalb", "床色黑", "deB kcalB", "B"},
        {"eldnub_kcalb", "袋纳收色黑", "eldnuB kcalB", "I"},
        {"eldnac_kcalb", "烛蜡色黑", "eldnaC kcalB", "B"},
        {"teprac_kcalb", "毯地色黑", "tepraC kcalB", "B"},
        {"eyd_kcalb", "料染色黑", "eyD kcalB", "I"},
        {"ssenrah_kcalb", "具挽色黑", "ssenraH kcalB", "I"},
        {"attocarret_kcalb", "瓦陶色黑", "attocarreT kcalB", "B"},
        {"loow_kcalb", "毛羊色黑", "looW kcalB", "B"},
        {"drehs_yrettop_edalb", "片陶样纹刃利", "drehS yrettoP edalB", "I"},
        {"ecanruf_tsalb", "炉高", "ecanruF tsalB", "B"},
        {"rennab_eulb", "帜旗色蓝", "rennaB eulB", "B"},
        {"deb_eulb", "床色蓝", "deB eulB", "B"},
        {"eldnub_eulb", "袋纳收色蓝", "eldnuB eulB", "I"},
        {"eldnac_eulb", "烛蜡色蓝", "eldnaC eulB", "B"},
        {"teprac_eulb", "毯地色蓝", "tepraC eulB", "B"},
        {"eyd_eulb", "料染色蓝", "eyD eulB", "I"},
        {"gge_eulb", "蛋鸡色蓝", "ggE eulB", "I"},
        {"ssenrah_eulb", "具挽色蓝", "ssenraH eulB", "I"},
        {"eci_eulb", "冰蓝", "ecI eulB", "B"},
        {"dihcro_eulb", "花兰", "dihcrO eulB", "B"},
        {"attocarret_eulb", "瓦陶色蓝", "attocarreT eulB", "B"},
        {"loow_eulb", "毛羊色蓝", "looW eulB", "B"},
        {"etalpmet_gnihtims_mirt_romra_tlob", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"enob", "头骨", "enoB", "I"},
        {"kcolb_enob", "块骨", "kcolB enoB", "B"},
        {"laem_enob", "粉骨", "laeM enoB", "I"},
        {"koob", "书", "kooB", "I"},
        {"flehskoob", "架书", "flehskooB", "B"},
        {"nrettap_rennab_detnedni_erudrob", "案图帜旗边纹波", "nrettaP rennaB detnednI erudroB", "I"},
        {"wob", "弓", "woB", "I"},
        {"lwob", "碗", "lwoB", "I"},
        {"laroc_niarb", "瑚珊纹脑", "laroC niarB", "B"},
        {"kcolb_laroc_niarb", "块瑚珊纹脑", "kcolB laroC niarB", "B"},
        {"naf_laroc_niarb", "扇瑚珊纹脑", "naF laroC niarB", "B"},
        {"daerb", "包面", "daerB", "I"},
        {"dor_ezeerb", "棒风旋", "doR ezeerB", "I"},
        {"drehs_yrettop_rewerb", "片陶样纹酿佳", "drehS yrettoP rewerB", "I"},
        {"dnats_gniwerb", "台造酿", "dnatS gniwerB", "B"},
        {"kcirb", "砖红", "kcirB", "I"},
        {"skcirb", "块砖红", "skcirB", "B"},
        {"rennab_nworb", "帜旗色棕", "rennaB nworB", "B"},
        {"deb_nworb", "床色棕", "deB nworB", "B"},
        {"eldnub_nworb", "袋纳收色棕", "eldnuB nworB", "I"},
        {"eldnac_nworb", "烛蜡色棕", "eldnaC nworB", "B"},
        {"teprac_nworb", "毯地色棕", "tepraC nworB", "B"},
        {"eyd_nworb", "料染色棕", "eyD nworB", "I"},
        {"gge_nworb", "蛋鸡色棕", "ggE nworB", "I"},
        {"ssenrah_nworb", "具挽色棕", "ssenraH nworB", "I"},
        {"moorhsum_nworb", "菇蘑色棕", "moorhsuM nworB", "B"},
        {"kcolb_moorhsum_nworb", "块方菇蘑色棕", "kcolB moorhsuM nworB", "B"},
        {"attocarret_nworb", "瓦陶色棕", "attocarreT nworB", "B"},
        {"loow_nworb", "毛羊色棕", "looW nworB", "B"},
        {"hsurb", "子刷", "hsurB", "I"},
        {"laroc_elbbub", "瑚珊泡气", "laroC elbbuB", "B"},
        {"kcolb_laroc_elbbub", "块瑚珊泡气", "kcolB laroC elbbuB", "B"},
        {"naf_laroc_elbbub", "扇瑚珊泡气", "naF laroC elbbuB", "B"},
        {"tekcub", "桶铁", "tekcuB", "I"},
        {"tsyhtema_gniddub", "岩母晶水紫", "tsyhtemA gnidduB", "B"},
        {"eldnub", "袋纳收", "eldnuB", "I"},
        {"drehs_yrettop_nrub", "片陶样纹焰烈", "drehS yrettoP nruB", "I"},
        {"hsub", "丛木灌", "hsuB", "B"},
        {"sutcac", "掌人仙", "sutcaC", "B"},
        {"rewolf_sutcac", "花掌人仙", "rewolF sutcaC", "B"},
        {"ekac", "糕蛋", "ekaC", "B"},
        {"eticlac", "石解方", "eticlaC", "B"},
        {"rosnes_klucs_detarbilac", "体测感匿幽频校", "rosneS klucS detarbilaC", "B"},
        {"erifpmac", "火营", "erifpmaC", "B"},
        {"eldnac", "烛蜡", "eldnaC", "B"},
        {"torrac", "卜萝胡", "torraC", "I"},
        {"kcits_a_no_torrac", "竿钓卜萝胡", "kcitS a no torraC", "I"},
        {"elbat_yhpargotrac", "台图制", "elbaT yhpargotraC", "B"},
        {"nikpmup_devrac", "瓜南刻雕", "nikpmuP devraC", "B"},
        {"nordluac", "锅药炼", "nordluaC", "B"},
        {"stoob_liamniahc", "子靴链锁", "stooB liamniahC", "I"},
        {"etalptsehc_liamniahc", "甲胸链锁", "etalptsehC liamniahC", "I"},
        {"temleh_liamniahc", "盔头链锁", "temleH liamniahC", "I"},
        {"sgniggel_liamniahc", "腿护链锁", "sgniggeL liamniahC", "I"},
        {"laocrahc", "炭木", "laocrahC", "I"},
        {"taob_yrrehc", "船木花樱", "taoB yrrehC", "I"},
        {"nottub_yrrehc", "钮按木花樱", "nottuB yrrehC", "B"},
        {"taob_tsehc_yrrehc", "船输运木花樱", "tsehC htiw taoB yrrehC", "I"},
        {"rood_yrrehc", "门木花樱", "rooD yrrehC", "B"},
        {"ecnef_yrrehc", "栏栅木花樱", "ecneF yrrehC", "B"},
        {"etag_ecnef_yrrehc", "门栏栅木花樱", "etaG ecneF yrrehC", "B"},
        {"ngis_gnignah_yrrehc", "牌示告木花樱式挂悬", "ngiS gnignaH yrrehC", "B"},
        {"sevael_yrrehc", "叶树花樱", "sevaeL yrrehC", "B"},
        {"gol_yrrehc", "木原花樱", "goL yrrehC", "B"},
        {"sknalp_yrrehc", "板木花樱", "sknalP yrrehC", "B"},
        {"etalp_erusserp_yrrehc", "板力压木花樱", "etalP erusserP yrrehC", "B"},
        {"gnilpas_yrrehc", "苗树花樱", "gnilpaS yrrehC", "B"},
        {"flehs_yrrehc", "架示展木花樱", "flehS yrrehC", "B"},
        {"ngis_yrrehc", "牌示告木花樱", "ngiS yrrehC", "B"},
        {"bals_yrrehc", "阶台木花樱", "balS yrrehC", "B"},
        {"roodpart_yrrehc", "门板活木花樱", "roodparT yrrehC", "B"},
        {"doow_yrrehc", "木花樱", "dooW yrrehC", "B"},
        {"tsehc", "子箱", "tsehC", "B"},
        {"tracenim_tsehc", "车矿输运", "tsehC htiw traceniM", "I"},
        {"nekcihc", "肉鸡生", "nekcihC waR", "I"},
        {"livna_deppihc", "砧铁的裂开", "livnA deppihC", "B"},
        {"flehskoob_delesihc", "架书纹雕", "flehskooB delesihC", "B"},
        {"skcirb_niser_delesihc", "块砖脂树纹雕", "skcirB niseR delesihC", "B"},
        {"skcirb_enots_delesihc", "砖石纹雕", "skcirB enotS delesihC", "B"},
        {"yalc", "土黏", "yalC", "B"},
        {"llab_yalc", "球土黏", "llaB yalC", "I"},
        {"kcolc", "钟时", "kcolC", "I"},
        {"mossolbeye_desolc", "花眸眼的合闭", "mossolbeyE desolC", "B"},
        {"laoc", "炭煤", "laoC", "I"},
        {"kcolb_laoc", "块炭煤", "laoC fo kcolB", "B"},
        {"ero_laoc", "石矿煤", "erO laoC", "B"},
        {"trid_esraoc", "土砂", "triD esraoC", "B"},
        {"etalpmet_gnihtims_mirt_romra_tsaoc", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"etalspeed_delbboc", "石圆岩板深", "etalspeeD delbboC", "B"},
        {"enotselbboc", "石圆", "enotselbboC", "B"},
        {"bewboc", "网蛛蜘", "bewboC", "B"},
        {"snaeb_aococ", "豆可可", "snaeB aocoC", "I"},
        {"doc", "鱼鳕生", "doC waR", "I"},
        {"tekcub_doc", "桶鱼鳕", "doC fo tekcuB", "I"},
        {"rotarapmoc", "器较比石红", "rotarapmoC enotsdeR", "B"},
        {"ssapmoc", "针南指", "ssapmoC", "I"},
        {"retsopmoc", "桶肥堆", "retsopmoC", "B"},
        {"tiudnoc", "心核涌潮", "tiudnoC", "B"},
        {"feeb_dekooc", "排牛", "kaetS", "I"},
        {"nekcihc_dekooc", "肉鸡熟", "nekcihC dekooC", "I"},
        {"doc_dekooc", "鱼鳕熟", "doC dekooC", "I"},
        {"nottum_dekooc", "肉羊熟", "nottuM dekooC", "I"},
        {"pohckrop_dekooc", "排猪熟", "pohckroP dekooC", "I"},
        {"tibbar_dekooc", "肉兔熟", "tibbaR dekooC", "I"},
        {"nomlas_dekooc", "鱼鲑熟", "nomlaS dekooC", "I"},
        {"eikooc", "奇曲", "eikooC", "I"},
        {"exa_reppoc", "斧铜", "exA reppoC", "I"},
        {"kcolb_reppoc", "块铜", "reppoC fo kcolB", "B"},
        {"stoob_reppoc", "子靴铜", "stooB reppoC", "I"},
        {"tsehc_reppoc", "子箱铜", "tsehC reppoC", "B"},
        {"etalptsehc_reppoc", "甲胸铜", "etalptsehC reppoC", "I"},
        {"rood_reppoc", "门铜", "rooD reppoC", "B"},
        {"temleh_reppoc", "盔头铜", "temleH reppoC", "I"},
        {"eoh_reppoc", "锄铜", "eoH reppoC", "I"},
        {"romra_esroh_reppoc", "铠马铜", "romrA esroH reppoC", "I"},
        {"togni_reppoc", "锭铜", "tognI reppoC", "I"},
        {"nretnal_reppoc", "笼灯铜", "nretnaL reppoC", "B"},
        {"sgniggel_reppoc", "腿护铜", "sgniggeL reppoC", "I"},
        {"teggun_reppoc", "粒铜", "tegguN reppoC", "I"},
        {"ero_reppoc", "石矿铜", "erO reppoC", "B"},
        {"exakcip_reppoc", "镐铜", "exakciP reppoC", "I"},
        {"levohs_reppoc", "锹铜", "levohS reppoC", "I"},
        {"drows_reppoc", "剑铜", "drowS reppoC", "I"},
        {"hcrot_reppoc", "把火铜", "hcroT reppoC", "B"},
        {"roodpart_reppoc", "门板活铜", "roodparT reppoC", "B"},
        {"rewolfnroc", "菊车矢", "rewolfnroC", "B"},
        {"skcirb_enots_dekcarc", "砖石纹裂", "skcirB enotS dekcarC", "B"},
        {"retfarc", "器成合", "retfarC", "B"},
        {"elbat_gnitfarc", "台作工", "elbaT gnitfarC", "B"},
        {"traeh_gnikaerc", "心之枝嘎", "traeH gnikaerC", "B"},
        {"nrettap_rennab_repeerc", "案图帜旗", "nrettaP rennaB", "I"},
        {"daeh_repeerc", "头的怕力苦", "daeH repeerC", "B"},
        {"wobssorc", "弩", "wobssorC", "I"},
        {"naidisbo_gniyrc", "石曜黑的泣哭", "naidisbO gniyrC", "B"},
        {"rennab_nayc", "帜旗色青", "rennaB nayC", "B"},
        {"deb_nayc", "床色青", "deB nayC", "B"},
        {"eldnub_nayc", "袋纳收色青", "eldnuB nayC", "I"},
        {"eldnac_nayc", "烛蜡色青", "eldnaC nayC", "B"},
        {"teprac_nayc", "毯地色青", "tepraC nayC", "B"},
        {"eyd_nayc", "料染色青", "eyD nayC", "I"},
        {"ssenrah_nayc", "具挽色青", "ssenraH nayC", "I"},
        {"attocarret_nayc", "瓦陶色青", "attocarreT nayC", "B"},
        {"loow_nayc", "毛羊色青", "looW nayC", "B"},
        {"livna_degamad", "砧铁的坏损", "livnA degamaD", "B"},
        {"noilednad", "英公蒲", "noilednaD", "B"},
        {"drehs_yrettop_regnad", "片陶样纹机危", "drehS yrettoP regnaD", "I"},
        {"taob_kao_krad", "船木橡色深", "taoB kaO kraD", "I"},
        {"nottub_kao_krad", "钮按木橡色深", "nottuB kaO kraD", "B"},
        {"taob_tsehc_kao_krad", "船输运木橡色深", "tsehC htiw taoB kaO kraD", "I"},
        {"rood_kao_krad", "门木橡色深", "rooD kaO kraD", "B"},
        {"ecnef_kao_krad", "栏栅木橡色深", "ecneF kaO kraD", "B"},
        {"etag_ecnef_kao_krad", "门栏栅木橡色深", "etaG ecneF kaO kraD", "B"},
        {"ngis_gnignah_kao_krad", "牌示告木橡色深式挂悬", "ngiS gnignaH kaO kraD", "B"},
        {"sevael_kao_krad", "叶树树橡色深", "sevaeL kaO kraD", "B"},
        {"gol_kao_krad", "木原木橡色深", "goL kaO kraD", "B"},
        {"sknalp_kao_krad", "板木木橡色深", "sknalP kaO kraD", "B"},
        {"etalp_erusserp_kao_krad", "板力压木橡色深", "etalP erusserP kaO kraD", "B"},
        {"gnilpas_kao_krad", "苗树树橡色深", "gnilpaS kaO kraD", "B"},
        {"flehs_kao_krad", "架示展木橡色深", "flehS kaO kraD", "B"},
        {"ngis_kao_krad", "牌示告木橡色深", "ngiS kaO kraD", "B"},
        {"bals_kao_krad", "阶台木橡色深", "balS kaO kraD", "B"},
        {"roodpart_kao_krad", "门板活木橡色深", "roodparT kaO kraD", "B"},
        {"doow_kao_krad", "木橡色深", "dooW kaO kraD", "B"},
        {"laroc_niarb_daed", "瑚珊纹脑的活失", "laroC niarB daeD", "B"},
        {"kcolb_laroc_niarb_daed", "块瑚珊纹脑的活失", "kcolB laroC niarB daeD", "B"},
        {"naf_laroc_niarb_daed", "扇瑚珊纹脑的活失", "naF laroC niarB daeD", "B"},
        {"laroc_elbbub_daed", "瑚珊泡气的活失", "laroC elbbuB daeD", "B"},
        {"kcolb_laroc_elbbub_daed", "块瑚珊泡气的活失", "kcolB laroC elbbuB daeD", "B"},
        {"naf_laroc_elbbub_daed", "扇瑚珊泡气的活失", "naF laroC elbbuB daeD", "B"},
        {"hsub_daed", "木灌的萎枯", "hsuB daeD", "B"},
        {"laroc_erif_daed", "瑚珊火的活失", "laroC eriF daeD", "B"},
        {"kcolb_laroc_erif_daed", "块瑚珊火的活失", "kcolB laroC eriF daeD", "B"},
        {"naf_laroc_erif_daed", "扇瑚珊火的活失", "naF laroC eriF daeD", "B"},
        {"laroc_nroh_daed", "瑚珊角鹿的活失", "laroC nroH daeD", "B"},
        {"kcolb_laroc_nroh_daed", "块瑚珊角鹿的活失", "kcolB laroC nroH daeD", "B"},
        {"naf_laroc_nroh_daed", "扇瑚珊角鹿的活失", "naF laroC nroH daeD", "B"},
        {"laroc_ebut_daed", "瑚珊管的活失", "laroC ebuT daeD", "B"},
        {"kcolb_laroc_ebut_daed", "块瑚珊管的活失", "kcolB laroC ebuT daeD", "B"},
        {"naf_laroc_ebut_daed", "扇瑚珊管的活失", "naF laroC ebuT daeD", "B"},
        {"top_detaroced", "罐陶纹饰", "toP detaroceD", "B"},
        {"etalspeed", "岩板深", "etalspeeD", "B"},
        {"ero_laoc_etalspeed", "石矿煤层深", "erO laoC etalspeeD", "B"},
        {"ero_reppoc_etalspeed", "石矿铜层深", "erO reppoC etalspeeD", "B"},
        {"ero_dnomaid_etalspeed", "石矿石钻层深", "erO dnomaiD etalspeeD", "B"},
        {"ero_dlareme_etalspeed", "石矿石宝绿层深", "erO dlaremE etalspeeD", "B"},
        {"ero_dlog_etalspeed", "石矿金层深", "erO dloG etalspeeD", "B"},
        {"ero_nori_etalspeed", "石矿铁层深", "erO norI etalspeeD", "B"},
        {"ero_sipal_etalspeed", "石矿石金青层深", "erO iluzaL sipaL etalspeeD", "B"},
        {"ero_enotsder_etalspeed", "石矿石红层深", "erO enotsdeR etalspeeD", "B"},
        {"liar_rotceted", "轨铁测探", "liaR rotceteD", "B"},
        {"dnomaid", "石钻", "dnomaiD", "I"},
        {"exa_dnomaid", "斧石钻", "exA dnomaiD", "I"},
        {"kcolb_dnomaid", "块石钻", "dnomaiD fo kcolB", "B"},
        {"stoob_dnomaid", "子靴石钻", "stooB dnomaiD", "I"},
        {"etalptsehc_dnomaid", "甲胸石钻", "etalptsehC dnomaiD", "I"},
        {"temleh_dnomaid", "盔头石钻", "temleH dnomaiD", "I"},
        {"eoh_dnomaid", "锄石钻", "eoH dnomaiD", "I"},
        {"romra_esroh_dnomaid", "铠马石钻", "romrA esroH dnomaiD", "I"},
        {"sgniggel_dnomaid", "腿护石钻", "sgniggeL dnomaiD", "I"},
        {"ero_dnomaid", "石矿石钻", "erO dnomaiD", "B"},
        {"exakcip_dnomaid", "镐石钻", "exakciP dnomaiD", "I"},
        {"levohs_dnomaid", "锹石钻", "levohS dnomaiD", "I"},
        {"drows_dnomaid", "剑石钻", "drowS dnomaiD", "I"},
        {"etiroid", "岩长闪", "etiroiD", "B"},
        {"trid", "土泥", "triD", "B"},
        {"htap_trid", "径土", "htaP triD", "B"},
        {"5_tnemgarf_csid", "片残片唱", "tnemgarF csiD", "I"},
        {"resnepsid", "器射发", "resnepsiD", "B"},
        {"plek_deird", "带海干", "pleK deirD", "I"},
        {"kcolb_plek_deird", "块带海干", "kcolB pleK deirD", "B"},
        {"reppord", "器掷投", "repporD", "B"},
        {"etalpmet_gnihtims_mirt_romra_enud", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"drahs_ohce", "片碎响回", "drahS ohcE", "I"},
        {"gge", "蛋鸡", "ggE", "I"},
        {"dlareme", "石宝绿", "dlaremE", "I"},
        {"kcolb_dlareme", "块石宝绿", "dlaremE fo kcolB", "B"},
        {"ero_dlareme", "石矿石宝绿", "erO dlaremE", "B"},
        {"koob_detnahcne", "书魔附", "kooB detnahcnE", "I"},
        {"elppa_nedlog_detnahcne", "果苹金魔附", "elppA nedloG detnahcnE", "I"},
        {"elbat_gnitnahcne", "台魔附", "elbaT gnitnahcnE", "B"},
        {"lraep_redne", "珠珍影末", "lraeP rednE", "I"},
        {"elttob_ecneirepxe", "瓶之魔附", "gnitnahcnE 'o elttoB", "I"},
        {"drehs_yrettop_rerolpxe", "片陶样纹险探", "drehS yrettoP rerolpxE", "I"},
        {"tsehc_reppoc_desopxe", "子箱铜的驳斑", "tsehC reppoC desopxE", "B"},
        {"rood_reppoc_desopxe", "门铜的驳斑", "rooD reppoC desopxE", "B"},
        {"nretnal_reppoc_desopxe", "笼灯铜的驳斑", "nretnaL reppoC desopxE", "B"},
        {"roodpart_reppoc_desopxe", "门板活铜的驳斑", "roodparT reppoC desopxE", "B"},
        {"dor_gninthgil_desopxe", "针雷避的驳斑", "doR gninthgiL desopxE", "B"},
        {"etalpmet_gnihtims_mirt_romra_eye", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"dnalmraf", "地耕", "dnalmraF", "B"},
        {"rehtaef", "毛羽", "rehtaeF", "I"},
        {"eye_redips_detnemref", "眼蛛酵发", "eyE redipS detnemreF", "I"},
        {"nref", "蕨", "nreF", "B"},
        {"nrettap_rennab_denosam_dleif", "案图帜旗纹砖", "nrettaP rennaB denosaM dleiF", "I"},
        {"pam_dellif", "图地", "paM", "I"},
        {"egrahc_erif", "弹焰火", "egrahC eriF", "I"},
        {"laroc_erif", "瑚珊火", "laroC eriF", "B"},
        {"kcolb_laroc_erif", "块瑚珊火", "kcolB laroC eriF", "B"},
        {"naf_laroc_erif", "扇瑚珊火", "naF laroC eriF", "B"},
        {"hsub_ylferif", "丛木灌虫火萤", "hsuB ylferiF", "B"},
        {"tekcor_krowerif", "箭火花烟", "tekcoR kroweriF", "I"},
        {"rats_krowerif", "星之火烟", "ratS kroweriF", "I"},
        {"dor_gnihsif", "竿鱼钓", "doR gnihsiF", "I"},
        {"elbat_gnihctelf", "台箭制", "elbaT gnihctelF", "B"},
        {"tnilf", "石燧", "tnilF", "I"},
        {"leets_dna_tnilf", "石火打", "leetS dna tnilF", "I"},
        {"etalpmet_gnihtims_mirt_romra_wolf", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"nrettap_rennab_wolf", "案图帜旗", "nrettaP rennaB", "I"},
        {"drehs_yrettop_wolf", "片陶样纹流涡", "drehS yrettoP wolF", "I"},
        {"nrettap_rennab_rewolf", "案图帜旗", "nrettaP rennaB", "I"},
        {"top_rewolf", "盆花", "toP rewolF", "B"},
        {"aelaza_gnirewolf", "丛花鹃杜的开盛", "aelazA gnirewolF", "B"},
        {"sevael_aelaza_gnirewolf", "叶树鹃杜的开盛", "sevaeL aelazA gnirewolF", "B"},
        {"drehs_yrettop_dneirf", "片陶样纹友挚", "drehS yrettoP dneirF", "I"},
        {"ecanruf", "炉熔", "ecanruF", "B"},
        {"tracenim_ecanruf", "车矿力动", "ecanruF htiw traceniM", "I"},
        {"ssalg", "璃玻", "ssalG", "B"},
        {"elttob_ssalg", "瓶璃玻", "elttoB ssalG", "I"},
        {"ecils_nolem_gniretsilg", "片瓜西的烁闪", "ecilS noleM gniretsilG", "I"},
        {"nrettap_rennab_ebolg", "案图帜旗", "nrettaP rennaB", "I"},
        {"seirreb_wolg", "果浆光发", "seirreB wolG", "I"},
        {"cas_kni_wolg", "囊墨光荧", "caS knI wolG", "I"},
        {"emarf_meti_wolg", "框示展品物光荧", "emarF metI wolG", "I"},
        {"nehcil_wolg", "衣地光发", "nehciL wolG", "B"},
        {"enotswolg", "石荧", "enotswolG", "B"},
        {"tsud_enotswolg", "粉石荧", "tsuD enotswolG", "I"},
        {"nroh_taog", "角羊山", "nroH taoG", "I"},
        {"kcolb_dlog", "块金", "dloG fo kcolB", "B"},
        {"togni_dlog", "锭金", "tognI dloG", "I"},
        {"teggun_dlog", "粒金", "tegguN dloG", "I"},
        {"ero_dlog", "石矿金", "erO dloG", "B"},
        {"elppa_nedlog", "果苹金", "elppA nedloG", "I"},
        {"exa_nedlog", "斧金", "exA nedloG", "I"},
        {"stoob_nedlog", "子靴金", "stooB nedloG", "I"},
        {"torrac_nedlog", "卜萝胡金", "torraC nedloG", "I"},
        {"etalptsehc_nedlog", "甲胸金", "etalptsehC nedloG", "I"},
        {"temleh_nedlog", "盔头金", "temleH nedloG", "I"},
        {"eoh_nedlog", "锄金", "eoH nedloG", "I"},
        {"romra_esroh_nedlog", "铠马金", "romrA esroH nedloG", "I"},
        {"sgniggel_nedlog", "腿护金", "sgniggeL nedloG", "I"},
        {"exakcip_nedlog", "镐金", "exakciP nedloG", "I"},
        {"levohs_nedlog", "锹金", "levohS nedloG", "I"},
        {"drows_nedlog", "剑金", "drowS nedloG", "I"},
        {"etinarg", "岩岗花", "etinarG", "B"},
        {"kcolb_ssarg", "块方草", "kcolB ssarG", "B"},
        {"levarg", "砾沙", "levarG", "B"},
        {"rennab_yarg", "帜旗色灰", "rennaB yarG", "B"},
        {"deb_yarg", "床色灰", "deB yarG", "B"},
        {"eldnub_yarg", "袋纳收色灰", "eldnuB yarG", "I"},
        {"eldnac_yarg", "烛蜡色灰", "eldnaC yarG", "B"},
        {"teprac_yarg", "毯地色灰", "tepraC yarG", "B"},
        {"eyd_yarg", "料染色灰", "eyD yarG", "I"},
        {"ssenrah_yarg", "具挽色灰", "ssenraH yarG", "I"},
        {"attocarret_yarg", "瓦陶色灰", "attocarreT yarG", "B"},
        {"loow_yarg", "毛羊色灰", "looW yarG", "B"},
        {"rennab_neerg", "帜旗色绿", "rennaB neerG", "B"},
        {"deb_neerg", "床色绿", "deB neerG", "B"},
        {"eldnub_neerg", "袋纳收色绿", "eldnuB neerG", "I"},
        {"eldnac_neerg", "烛蜡色绿", "eldnaC neerG", "B"},
        {"teprac_neerg", "毯地色绿", "tepraC neerG", "B"},
        {"eyd_neerg", "料染色绿", "eyD neerG", "I"},
        {"ssenrah_neerg", "具挽色绿", "ssenraH neerG", "I"},
        {"attocarret_neerg", "瓦陶色绿", "attocarreT neerG", "B"},
        {"loow_neerg", "毛羊色绿", "looW neerG", "B"},
        {"enotsdnirg", "轮砂", "enotsdnirG", "B"},
        {"redwopnug", "药火", "redwopnuG", "I"},
        {"nrettap_rennab_retsug", "案图帜旗", "nrettaP rennaB", "I"},
        {"drehs_yrettop_retsug", "片陶样纹风旋", "drehS yrettoP retsuG", "I"},
        {"stoor_gnignah", "根垂", "stooR gnignaH", "B"},
        {"kcolb_yah", "捆草干", "elaB yaH", "B"},
        {"aes_eht_fo_traeh", "心之洋海", "aeS eht fo traeH", "I"},
        {"drehs_yrettop_traeh", "片陶样纹心爱", "drehS yrettoP traeH", "I"},
        {"drehs_yrettop_kaerbtraeh", "片陶样纹碎心", "drehS yrettoP kaerbtraeH", "I"},
        {"eroc_yvaeh", "心核重沉", "eroC yvaeH", "B"},
        {"etalp_erusserp_dethgiew_yvaeh", "板力压重测质重", "etalP erusserP dethgieW yvaeH", "B"},
        {"kcolb_yenoh", "块蜜蜂", "kcolB yenoH", "B"},
        {"elttob_yenoh", "瓶蜜蜂", "elttoB yenoH", "I"},
        {"bmocyenoh", "脾蜜", "bmocyenoH", "I"},
        {"reppoh", "斗漏", "reppoH", "B"},
        {"tracenim_reppoh", "车矿斗漏", "reppoH htiw traceniM", "I"},
        {"laroc_nroh", "瑚珊角鹿", "laroC nroH", "B"},
        {"kcolb_laroc_nroh", "块瑚珊角鹿", "kcolB laroC nroH", "B"},
        {"naf_laroc_nroh", "扇瑚珊角鹿", "naF laroC nroH", "B"},
        {"etalpmet_gnihtims_mirt_romra_tsoh", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"drehs_yrettop_lwoh", "片陶样纹嚎狼", "drehS yrettoP lwoH", "I"},
        {"eci", "冰", "ecI", "B"},
        {"etalspeed_detsefni", "岩板深蚀虫", "etalspeeD detsefnI", "B"},
        {"enots_detsefni", "头石蚀虫", "enotS detsefnI", "B"},
        {"cas_kni", "囊墨", "caS knI", "I"},
        {"exa_nori", "斧铁", "exA norI", "I"},
        {"srab_nori", "杆栏铁", "sraB norI", "B"},
        {"kcolb_nori", "块铁", "norI fo kcolB", "B"},
        {"stoob_nori", "子靴铁", "stooB norI", "I"},
        {"niahc_nori", "链铁", "niahC norI", "B"},
        {"etalptsehc_nori", "甲胸铁", "etalptsehC norI", "I"},
        {"rood_nori", "门铁", "rooD norI", "B"},
        {"temleh_nori", "盔头铁", "temleH norI", "I"},
        {"eoh_nori", "锄铁", "eoH norI", "I"},
        {"romra_esroh_nori", "铠马铁", "romrA esroH norI", "I"},
        {"togni_nori", "锭铁", "tognI norI", "I"},
        {"sgniggel_nori", "腿护铁", "sgniggeL norI", "I"},
        {"teggun_nori", "粒铁", "tegguN norI", "I"},
        {"ero_nori", "石矿铁", "erO norI", "B"},
        {"exakcip_nori", "镐铁", "exakciP norI", "I"},
        {"levohs_nori", "锹铁", "levohS norI", "I"},
        {"drows_nori", "剑铁", "drowS norI", "I"},
        {"roodpart_nori", "门板活铁", "roodparT norI", "B"},
        {"emarf_meti", "框示展品物", "emarF metI", "I"},
        {"nretnal_o_kcaj", "灯瓜南", "nretnaL'o kcaJ", "B"},
        {"xobekuj", "机片唱", "xobekuJ", "B"},
        {"taob_elgnuj", "船木林丛", "taoB elgnuJ", "I"},
        {"nottub_elgnuj", "钮按木林丛", "nottuB elgnuJ", "B"},
        {"taob_tsehc_elgnuj", "船输运木林丛", "tsehC htiw taoB elgnuJ", "I"},
        {"rood_elgnuj", "门木林丛", "rooD elgnuJ", "B"},
        {"ecnef_elgnuj", "栏栅木林丛", "ecneF elgnuJ", "B"},
        {"etag_ecnef_elgnuj", "门栏栅木林丛", "etaG ecneF elgnuJ", "B"},
        {"ngis_gnignah_elgnuj", "牌示告木林丛式挂悬", "ngiS gnignaH elgnuJ", "B"},
        {"sevael_elgnuj", "叶树林丛", "sevaeL elgnuJ", "B"},
        {"gol_elgnuj", "木原林丛", "goL elgnuJ", "B"},
        {"sknalp_elgnuj", "板木林丛", "sknalP elgnuJ", "B"},
        {"etalp_erusserp_elgnuj", "板力压木林丛", "etalP erusserP elgnuJ", "B"},
        {"gnilpas_elgnuj", "苗树林丛", "gnilpaS elgnuJ", "B"},
        {"flehs_elgnuj", "架示展木林丛", "flehS elgnuJ", "B"},
        {"ngis_elgnuj", "牌示告木林丛", "ngiS elgnuJ", "B"},
        {"bals_elgnuj", "阶台木林丛", "balS elgnuJ", "B"},
        {"roodpart_elgnuj", "门板活木林丛", "roodparT elgnuJ", "B"},
        {"doow_elgnuj", "木林丛", "dooW elgnuJ", "B"},
        {"plek", "带海", "pleK", "B"},
        {"reddal", "子梯", "reddaL", "B"},
        {"nretnal", "笼灯", "nretnaL", "B"},
        {"kcolb_sipal", "块石金青", "iluzaL sipaL fo kcolB", "B"},
        {"iluzal_sipal", "石金青", "iluzaL sipaL", "I"},
        {"ero_sipal", "石矿石金青", "erO iluzaL sipaL", "B"},
        {"dub_tsyhtema_egral", "芽晶紫型大", "duB tsyhtemA egraL", "B"},
        {"nref_egral", "蕨型大", "nreF egraL", "B"},
        {"tekcub_aval", "桶岩熔", "tekcuB avaL", "I"},
        {"dael", "绳拴", "daeL", "I"},
        {"rettil_fael", "堆叶枯", "rettiL faeL", "B"},
        {"rehtael", "革皮", "rehtaeL", "I"},
        {"stoob_rehtael", "子靴革皮", "stooB rehtaeL", "I"},
        {"etalptsehc_rehtael", "套外革皮", "cinuT rehtaeL", "I"},
        {"temleh_rehtael", "子帽革皮", "paC rehtaeL", "I"},
        {"romra_esroh_rehtael", "铠马革皮", "romrA esroH rehtaeL", "I"},
        {"sgniggel_rehtael", "子裤革皮", "stnaP rehtaeL", "I"},
        {"nretcel", "台讲", "nretceL", "B"},
        {"revel", "杆拉", "reveL", "B"},
        {"rennab_eulb_thgil", "帜旗色蓝淡", "rennaB eulB thgiL", "B"},
        {"deb_eulb_thgil", "床色蓝淡", "deB eulB thgiL", "B"},
        {"eldnub_eulb_thgil", "袋纳收色蓝淡", "eldnuB eulB thgiL", "I"},
        {"eldnac_eulb_thgil", "烛蜡色蓝淡", "eldnaC eulB thgiL", "B"},
        {"teprac_eulb_thgil", "毯地色蓝淡", "tepraC eulB thgiL", "B"},
        {"eyd_eulb_thgil", "料染色蓝淡", "eyD eulB thgiL", "I"},
        {"ssenrah_eulb_thgil", "具挽色蓝淡", "ssenraH eulB thgiL", "I"},
        {"attocarret_eulb_thgil", "瓦陶色蓝淡", "attocarreT eulB thgiL", "B"},
        {"loow_eulb_thgil", "毛羊色蓝淡", "looW eulB thgiL", "B"},
        {"rennab_yarg_thgil", "帜旗色灰淡", "rennaB yarG thgiL", "B"},
        {"deb_yarg_thgil", "床色灰淡", "deB yarG thgiL", "B"},
        {"eldnub_yarg_thgil", "袋纳收色灰淡", "eldnuB yarG thgiL", "I"},
        {"eldnac_yarg_thgil", "烛蜡色灰淡", "eldnaC yarG thgiL", "B"},
        {"teprac_yarg_thgil", "毯地色灰淡", "tepraC yarG thgiL", "B"},
        {"eyd_yarg_thgil", "料染色灰淡", "eyD yarG thgiL", "I"},
        {"ssenrah_yarg_thgil", "具挽色灰淡", "ssenraH yarG thgiL", "I"},
        {"attocarret_yarg_thgil", "瓦陶色灰淡", "attocarreT yarG thgiL", "B"},
        {"loow_yarg_thgil", "毛羊色灰淡", "looW yarG thgiL", "B"},
        {"etalp_erusserp_dethgiew_thgil", "板力压重测质轻", "etalP erusserP dethgieW thgiL", "B"},
        {"dor_gninthgil", "针雷避", "doR gninthgiL", "B"},
        {"calil", "香丁", "caliL", "B"},
        {"yellav_eht_fo_ylil", "兰铃", "yellaV eht fo yliL", "B"},
        {"dap_ylil", "莲睡", "daP yliL", "B"},
        {"rennab_emil", "帜旗色绿黄", "rennaB emiL", "B"},
        {"deb_emil", "床色绿黄", "deB emiL", "B"},
        {"eldnub_emil", "袋纳收色绿黄", "eldnuB emiL", "I"},
        {"eldnac_emil", "烛蜡色绿黄", "eldnaC emiL", "B"},
        {"teprac_emil", "毯地色绿黄", "tepraC emiL", "B"},
        {"eyd_emil", "料染色绿黄", "eyD emiL", "I"},
        {"ssenrah_emil", "具挽色绿黄", "ssenraH emiL", "I"},
        {"attocarret_emil", "瓦陶色绿黄", "attocarreT emiL", "B"},
        {"loow_emil", "毛羊色绿黄", "looW emiL", "B"},
        {"noitop_gniregnil", "水药留滞", "noitoP gniregniL", "I"},
        {"enotsedol", "石磁", "enotsedoL", "B"},
        {"mool", "机布织", "mooL", "B"},
        {"ecam", "锤重", "ecaM", "I"},
        {"rennab_atnegam", "帜旗色红品", "rennaB atnegaM", "B"},
        {"deb_atnegam", "床色红品", "deB atnegaM", "B"},
        {"eldnub_atnegam", "袋纳收色红品", "eldnuB atnegaM", "I"},
        {"eldnac_atnegam", "烛蜡色红品", "eldnaC atnegaM", "B"},
        {"teprac_atnegam", "毯地色红品", "tepraC atnegaM", "B"},
        {"eyd_atnegam", "料染色红品", "eyD atnegaM", "I"},
        {"ssenrah_atnegam", "具挽色红品", "ssenraH atnegaM", "I"},
        {"attocarret_atnegam", "瓦陶色红品", "attocarreT atnegaM", "B"},
        {"loow_atnegam", "毛羊色红品", "looW atnegaM", "B"},
        {"taob_evorgnam", "船木树红", "taoB evorgnaM", "I"},
        {"nottub_evorgnam", "钮按木树红", "nottuB evorgnaM", "B"},
        {"taob_tsehc_evorgnam", "船输运木树红", "tsehC htiw taoB evorgnaM", "I"},
        {"rood_evorgnam", "门木树红", "rooD evorgnaM", "B"},
        {"ecnef_evorgnam", "栏栅木树红", "ecneF evorgnaM", "B"},
        {"etag_ecnef_evorgnam", "门栏栅木树红", "etaG ecneF evorgnaM", "B"},
        {"ngis_gnignah_evorgnam", "牌示告木树红式挂悬", "ngiS gnignaH evorgnaM", "B"},
        {"sevael_evorgnam", "叶树树红", "sevaeL evorgnaM", "B"},
        {"gol_evorgnam", "木原树红", "goL evorgnaM", "B"},
        {"sknalp_evorgnam", "板木树红", "sknalP evorgnaM", "B"},
        {"etalp_erusserp_evorgnam", "板力压木树红", "etalP erusserP evorgnaM", "B"},
        {"elugaporp_evorgnam", "苗生胎树红", "elugaporP evorgnaM", "B"},
        {"stoor_evorgnam", "根树红", "stooR evorgnaM", "B"},
        {"flehs_evorgnam", "架示展木树红", "flehS evorgnaM", "B"},
        {"ngis_evorgnam", "牌示告木树红", "ngiS evorgnaM", "B"},
        {"bals_evorgnam", "阶台木树红", "balS evorgnaM", "B"},
        {"roodpart_evorgnam", "门板活木树红", "roodparT evorgnaM", "B"},
        {"doow_evorgnam", "木树红", "dooW evorgnaM", "B"},
        {"pam", "图地空", "paM ytpmE", "I"},
        {"dub_tsyhtema_muidem", "芽晶紫型中", "duB tsyhtemA muideM", "B"},
        {"nolem", "瓜西", "noleM", "B"},
        {"sdees_nolem", "子种瓜西", "sdeeS noleM", "I"},
        {"ecils_nolem", "片瓜西", "ecilS noleM", "I"},
        {"tekcub_klim", "桶奶", "tekcuB kliM", "I"},
        {"tracenim", "车矿", "traceniM", "I"},
        {"drehs_yrettop_renim", "片陶样纹矿采", "drehS yrettoP reniM", "I"},
        {"nrettap_rennab_gnajom", "案图帜旗", "nrettaP rennaB", "I"},
        {"kcolb_ssom", "块藓苔", "kcolB ssoM", "B"},
        {"teprac_ssom", "藓苔地覆", "tepraC ssoM", "B"},
        {"enotselbboc_yssom", "石苔", "enotselbboC yssoM", "B"},
        {"skcirb_enots_yssom", "砖石苔", "skcirB enotS yssoM", "B"},
        {"drehs_yrettop_renruom", "片陶样纹恸悲", "drehS yrettoP renruoM", "I"},
        {"dum", "巴泥", "duM", "B"},
        {"skcirb_dum", "砖泥", "skcirB duM", "B"},
        {"stoor_evorgnam_yddum", "根树红的泥沾", "stooR evorgnaM ydduM", "B"},
        {"mets_moorhsum", "柄菇蘑", "metS moorhsuM", "B"},
        {"wets_moorhsum", "煲菇蘑", "wetS moorhsuM", "I"},
        {"11_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"31_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"5_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"skcolb_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"tac_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"prihc_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"rotaerc_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"xob_cisum_rotaerc_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"raf_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"nekcihc_aval_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"llam_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"ihollem_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"edisrehto_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"ecipicerp_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"ciler_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"lats_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"darts_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"tiaw_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"draw_csid_cisum", "片唱乐音", "csiD cisuM", "I"},
        {"nottum", "肉羊生", "nottuM waR", "I"},
        {"muilecym", "体丝菌", "muilecyM", "B"},
        {"gat_eman", "牌名命", "gaT emaN", "I"},
        {"llehs_sulituan", "壳螺鹉鹦", "llehS sulituaN", "I"},
        {"kcirb_rehten", "砖界下", "kcirB rehteN", "I"},
        {"ecnef_kcirb_rehten", "栏栅砖界下", "ecneF kcirB rehteN", "B"},
        {"skcirb_rehten", "块砖界下", "skcirB rehteN", "B"},
        {"kcarrehten", "岩界下", "kcarrehteN", "B"},
        {"kcolb_eton", "盒符音", "kcolB etoN", "B"},
        {"taob_kao", "船木橡", "taoB kaO", "I"},
        {"nottub_kao", "钮按木橡", "nottuB kaO", "B"},
        {"taob_tsehc_kao", "船输运木橡", "tsehC htiw taoB kaO", "I"},
        {"rood_kao", "门木橡", "rooD kaO", "B"},
        {"ecnef_kao", "栏栅木橡", "ecneF kaO", "B"},
        {"etag_ecnef_kao", "门栏栅木橡", "etaG ecneF kaO", "B"},
        {"ngis_gnignah_kao", "牌示告木橡式挂悬", "ngiS gnignaH kaO", "B"},
        {"sevael_kao", "叶树树橡", "sevaeL kaO", "B"},
        {"gol_kao", "木原木橡", "goL kaO", "B"},
        {"sknalp_kao", "板木木橡", "sknalP kaO", "B"},
        {"etalp_erusserp_kao", "板力压木橡", "etalP erusserP kaO", "B"},
        {"gnilpas_kao", "苗树树橡", "gnilpaS kaO", "B"},
        {"flehs_kao", "架示展木橡", "flehS kaO", "B"},
        {"ngis_kao", "牌示告木橡", "ngiS kaO", "B"},
        {"bals_kao", "阶台木橡", "balS kaO", "B"},
        {"roodpart_kao", "门板活木橡", "roodparT kaO", "B"},
        {"doow_kao", "木橡", "dooW kaO", "B"},
        {"naidisbo", "石曜黑", "naidisbO", "B"},
        {"elttob_suonimo", "瓶之祥不", "elttoB suonimO", "I"},
        {"yek_lairt_suonimo", "匙钥炼试祥不", "yeK lairT suonimO", "I"},
        {"mossolbeye_nepo", "花眸眼的开张", "mossolbeyE nepO", "B"},
        {"rennab_egnaro", "帜旗色橙", "rennaB egnarO", "B"},
        {"deb_egnaro", "床色橙", "deB egnarO", "B"},
        {"eldnub_egnaro", "袋纳收色橙", "eldnuB egnarO", "I"},
        {"eldnac_egnaro", "烛蜡色橙", "eldnaC egnarO", "B"},
        {"teprac_egnaro", "毯地色橙", "tepraC egnarO", "B"},
        {"eyd_egnaro", "料染色橙", "eyD egnarO", "I"},
        {"ssenrah_egnaro", "具挽色橙", "ssenraH egnarO", "I"},
        {"attocarret_egnaro", "瓦陶色橙", "attocarreT egnarO", "B"},
        {"pilut_egnaro", "香金郁色橙", "piluT egnarO", "B"},
        {"loow_egnaro", "毛羊色橙", "looW egnarO", "B"},
        {"ysiad_eyexo", "菊滨", "ysiaD eyexO", "B"},
        {"tsehc_reppoc_dezidixo", "子箱铜的化氧", "tsehC reppoC dezidixO", "B"},
        {"rood_reppoc_dezidixo", "门铜的化氧", "rooD reppoC dezidixO", "B"},
        {"nretnal_reppoc_dezidixo", "笼灯铜的化氧", "nretnaL reppoC dezidixO", "B"},
        {"roodpart_reppoc_dezidixo", "门板活铜的化氧", "roodparT reppoC dezidixO", "B"},
        {"dor_gninthgil_dezidixo", "针雷避的化氧", "doR gninthgiL dezidixO", "B"},
        {"eci_dekcap", "冰浮", "ecI dekcaP", "B"},
        {"dum_dekcap", "坯泥", "duM dekcaP", "B"},
        {"gnitniap", "画", "gnitniaP", "I"},
        {"ssom_gnignah_elap", "须垂白苍", "ssoM gnignaH elaP", "B"},
        {"kcolb_ssom_elap", "块藓苔白苍", "kcolB ssoM elaP", "B"},
        {"teprac_ssom_elap", "藓苔地覆白苍", "tepraC ssoM elaP", "B"},
        {"taob_kao_elap", "船木橡白苍", "taoB kaO elaP", "I"},
        {"nottub_kao_elap", "钮按木橡白苍", "nottuB kaO elaP", "B"},
        {"taob_tsehc_kao_elap", "船输运木橡白苍", "tsehC htiw taoB kaO elaP", "I"},
        {"rood_kao_elap", "门木橡白苍", "rooD kaO elaP", "B"},
        {"ecnef_kao_elap", "栏栅木橡白苍", "ecneF kaO elaP", "B"},
        {"etag_ecnef_kao_elap", "门栏栅木橡白苍", "etaG ecneF kaO elaP", "B"},
        {"ngis_gnignah_kao_elap", "牌示告木橡白苍式挂悬", "ngiS gnignaH kaO elaP", "B"},
        {"sevael_kao_elap", "叶树树橡白苍", "sevaeL kaO elaP", "B"},
        {"gol_kao_elap", "木原木橡白苍", "goL kaO elaP", "B"},
        {"sknalp_kao_elap", "板木木橡白苍", "sknalP kaO elaP", "B"},
        {"etalp_erusserp_kao_elap", "板力压木橡白苍", "etalP erusserP kaO elaP", "B"},
        {"gnilpas_kao_elap", "苗树树橡白苍", "gnilpaS kaO elaP", "B"},
        {"flehs_kao_elap", "架示展木橡白苍", "flehS kaO elaP", "B"},
        {"ngis_kao_elap", "牌示告木橡白苍", "ngiS kaO elaP", "B"},
        {"bals_kao_elap", "阶台木橡白苍", "balS kaO elaP", "B"},
        {"roodpart_kao_elap", "门板活木橡白苍", "roodparT kaO elaP", "B"},
        {"doow_kao_elap", "木橡白苍", "dooW kaO elaP", "B"},
        {"repap", "纸", "repaP", "I"},
        {"ynoep", "丹牡", "ynoeP", "B"},
        {"enarbmem_motnahp", "膜翼幻", "enarbmeM motnahP", "I"},
        {"rennab_knip", "帜旗色红粉", "rennaB kniP", "B"},
        {"deb_knip", "床色红粉", "deB kniP", "B"},
        {"eldnub_knip", "袋纳收色红粉", "eldnuB kniP", "I"},
        {"eldnac_knip", "烛蜡色红粉", "eldnaC kniP", "B"},
        {"teprac_knip", "毯地色红粉", "tepraC kniP", "B"},
        {"eyd_knip", "料染色红粉", "eyD kniP", "I"},
        {"ssenrah_knip", "具挽色红粉", "ssenraH kniP", "I"},
        {"slatep_knip", "簇花色红粉", "slateP kniP", "B"},
        {"attocarret_knip", "瓦陶色红粉", "attocarreT kniP", "B"},
        {"pilut_knip", "香金郁色红粉", "piluT kniP", "B"},
        {"loow_knip", "毛羊色红粉", "looW kniP", "B"},
        {"notsip", "塞活", "notsiP", "B"},
        {"tnalp_rehctip", "草子瓶", "tnalP rehctiP", "B"},
        {"dop_rehctip", "果荚草子瓶", "doP rehctiP", "I"},
        {"daeh_reyalp", "头的家玩", "daeH reyalP", "B"},
        {"drehs_yrettop_ytnelp", "片陶样纹饶富", "drehS yrettoP ytnelP", "I"},
        {"lozdop", "土化灰", "lozdoP", "B"},
        {"enotspird_detniop", "锥石水滴", "enotspirD detnioP", "B"},
        {"otatop_suonosiop", "薯铃马毒", "otatoP suonosioP", "I"},
        {"yppop", "人美虞", "yppoP", "B"},
        {"pohckrop", "排猪生", "pohckroP waR", "I"},
        {"otatop", "薯铃马", "otatoP", "I"},
        {"noitop", "水药", "noitoP", "I"},
        {"tekcub_wons_redwop", "桶雪细", "tekcuB wonS redwoP", "I"},
        {"liar_derewop", "轨铁力动", "liaR derewoP", "B"},
        {"eniramsirp", "石晶海", "eniramsirP", "B"},
        {"slatsyrc_eniramsirp", "粒砂晶海", "slatsyrC eniramsirP", "I"},
        {"drahs_eniramsirp", "片碎晶海", "drahS eniramsirP", "I"},
        {"drehs_yrettop_ezirp", "片陶样纹宝珍", "drehS yrettoP ezirP", "I"},
        {"hsifreffup", "豚河", "hsifreffuP", "I"},
        {"tekcub_hsifreffup", "桶豚河", "hsifreffuP fo tekcuB", "I"},
        {"nikpmup", "瓜南", "nikpmuP", "B"},
        {"eip_nikpmup", "派瓜南", "eiP nikpmuP", "I"},
        {"sdees_nikpmup", "子种瓜南", "sdeeS nikpmuP", "I"},
        {"rennab_elprup", "帜旗色紫", "rennaB elpruP", "B"},
        {"deb_elprup", "床色紫", "deB elpruP", "B"},
        {"eldnub_elprup", "袋纳收色紫", "eldnuB elpruP", "I"},
        {"eldnac_elprup", "烛蜡色紫", "eldnaC elpruP", "B"},
        {"teprac_elprup", "毯地色紫", "tepraC elpruP", "B"},
        {"eyd_elprup", "料染色紫", "eyD elpruP", "I"},
        {"ssenrah_elprup", "具挽色紫", "ssenraH elpruP", "I"},
        {"attocarret_elprup", "瓦陶色紫", "attocarreT elpruP", "B"},
        {"loow_elprup", "毛羊色紫", "looW elpruP", "B"},
        {"tibbar", "肉兔生", "tibbaR waR", "I"},
        {"toof_tibbar", "脚子兔", "tooF s'tibbaR", "I"},
        {"edih_tibbar", "皮子兔", "ediH tibbaR", "I"},
        {"wets_tibbar", "煲肉兔", "wetS tibbaR", "I"},
        {"liar", "轨铁", "liaR", "B"},
        {"etalpmet_gnihtims_mirt_romra_resiar", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"reppoc_war", "铜粗", "reppoC waR", "I"},
        {"kcolb_reppoc_war", "块铜粗", "reppoC waR fo kcolB", "B"},
        {"dlog_war", "金粗", "dloG waR", "I"},
        {"kcolb_dlog_war", "块金粗", "dloG waR fo kcolB", "B"},
        {"nori_war", "铁粗", "norI waR", "I"},
        {"kcolb_nori_war", "块铁粗", "norI waR fo kcolB", "B"},
        {"ssapmoc_yrevocer", "针指溯追", "ssapmoC yrevoceR", "I"},
        {"rennab_der", "帜旗色红", "rennaB deR", "B"},
        {"deb_der", "床色红", "deB deR", "B"},
        {"eldnub_der", "袋纳收色红", "eldnuB deR", "I"},
        {"eldnac_der", "烛蜡色红", "eldnaC deR", "B"},
        {"teprac_der", "毯地色红", "tepraC deR", "B"},
        {"eyd_der", "料染色红", "eyD deR", "I"},
        {"ssenrah_der", "具挽色红", "ssenraH deR", "I"},
        {"moorhsum_der", "菇蘑色红", "moorhsuM deR", "B"},
        {"kcolb_moorhsum_der", "块方菇蘑色红", "kcolB moorhsuM deR", "B"},
        {"dnas_der", "沙红", "dnaS deR", "B"},
        {"enotsdnas_der", "岩砂红", "enotsdnaS deR", "B"},
        {"attocarret_der", "瓦陶色红", "attocarreT deR", "B"},
        {"pilut_der", "香金郁色红", "piluT deR", "B"},
        {"loow_der", "毛羊色红", "looW deR", "B"},
        {"enotsder", "粉石红", "tsuD enotsdeR", "I"},
        {"kcolb_enotsder", "块石红", "enotsdeR fo kcolB", "B"},
        {"pmal_enotsder", "灯石红", "pmaL enotsdeR", "B"},
        {"ero_enotsder", "石矿石红", "erO enotsdeR", "B"},
        {"hcrot_enotsder", "把火石红", "hcroT enotsdeR", "B"},
        {"retaeper", "器继中石红", "retaepeR enotsdeR", "B"},
        {"kcolb_niser", "块脂树", "niseR fo kcolB", "B"},
        {"kcirb_niser", "砖脂树", "kcirB niseR", "I"},
        {"bals_kcirb_niser", "阶台砖脂树", "balS kcirB niseR", "B"},
        {"skcirb_niser", "块砖脂树", "skcirB niseR", "B"},
        {"pmulc_niser", "团脂树", "pmulC niseR", "B"},
        {"rohcna_nwapser", "锚生重", "rohcnA nwapseR", "B"},
        {"trid_detoor", "土泥根缠", "triD detooR", "B"},
        {"hsub_esor", "丛瑰玫", "hsuB esoR", "B"},
        {"hself_nettor", "肉腐", "hselF nettoR", "I"},
        {"elddas", "鞍", "elddaS", "I"},
        {"nomlas", "鱼鲑生", "nomlaS waR", "I"},
        {"tekcub_nomlas", "桶鱼鲑", "nomlaS fo tekcuB", "I"},
        {"dnas", "子沙", "dnaS", "B"},
        {"enotsdnas", "岩砂", "enotsdnaS", "B"},
        {"gnidloffacs", "架手脚", "gnidloffacS", "B"},
        {"drehs_yrettop_eparcs", "片陶样纹削刮", "drehS yrettoP eparcS", "I"},
        {"klucs", "块匿幽", "klucS", "B"},
        {"tsylatac_klucs", "体发催匿幽", "tsylataC klucS", "B"},
        {"rosnes_klucs", "体测感匿幽", "rosneS klucS", "B"},
        {"rekeirhs_klucs", "体啸尖匿幽", "rekeirhS klucS", "B"},
        {"niev_klucs", "络脉匿幽", "nieV klucS", "B"},
        {"nretnal_aes", "灯晶海", "nretnaL aeS", "B"},
        {"elkcip_aes", "菜泡海", "elkciP aeS", "B"},
        {"ssargaes", "草海", "ssargaeS", "B"},
        {"etalpmet_gnihtims_mirt_romra_yrtnes", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"etalpmet_gnihtims_mirt_romra_repahs", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"drehs_yrettop_faehs", "片陶样纹捆麦", "drehS yrettoP faehS", "I"},
        {"sraehs", "刀剪", "sraehS", "I"},
        {"drehs_yrettop_retlehs", "片陶样纹荫树", "drehS yrettoP retlehS", "I"},
        {"dleihs", "牌盾", "dleihS", "I"},
        {"ssarg_yrd_trohs", "丛草枯矮", "ssarG yrD trohS", "B"},
        {"ssarg_trohs", "丛草矮", "ssarG trohS", "B"},
        {"thgilmoorhs", "体光菌", "thgilmoorhS", "B"},
        {"etalpmet_gnihtims_mirt_romra_ecnelis", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"lluks_noteleks", "颅头髅骷", "llukS notelekS", "B"},
        {"drehs_yrettop_lluks", "片陶样纹颅头", "drehS yrettoP llukS", "I"},
        {"llab_emils", "球液黏", "llabemilS", "I"},
        {"kcolb_emils", "块液黏", "kcolB emilS", "B"},
        {"dub_tsyhtema_llams", "芽晶紫型小", "duB tsyhtemA llamS", "B"},
        {"faelpird_llams", "叶滴垂型小", "faelpirD llamS", "B"},
        {"elbat_gnihtims", "台造锻", "elbaT gnihtimS", "B"},
        {"rekoms", "炉熏烟", "rekomS", "B"},
        {"tlasab_htooms", "岩武玄滑平", "tlasaB htoomS", "B"},
        {"enots_htooms", "头石滑平", "enotS htoomS", "B"},
        {"bals_enots_htooms", "阶台头石滑平", "balS enotS htoomS", "B"},
        {"gge_reffins", "蛋兽探嗅", "ggE reffinS", "B"},
        {"drehs_yrettop_trons", "片陶样纹探嗅", "drehS yrettoP tronS", "I"},
        {"wons", "雪", "wonS", "B"},
        {"kcolb_wons", "块雪", "kcolB wonS", "B"},
        {"llabwons", "球雪", "llabwonS", "I"},
        {"erifpmac_luos", "火营魂灵", "erifpmaC luoS", "B"},
        {"nretnal_luos", "笼灯魂灵", "nretnaL luoS", "B"},
        {"dnas_luos", "沙魂灵", "dnaS luoS", "B"},
        {"hcrot_luos", "把火魂灵", "hcroT luoS", "B"},
        {"worra_lartceps", "箭灵光", "worrA lartcepS", "I"},
        {"eye_redips", "眼蛛蜘", "eyE redipS", "I"},
        {"noitop_hsalps", "水药溅喷", "noitoP hsalpS", "I"},
        {"egnops", "绵海", "egnopS", "B"},
        {"mossolb_erops", "花子孢", "mossolB eropS", "B"},
        {"taob_ecurps", "船木杉云", "taoB ecurpS", "I"},
        {"nottub_ecurps", "钮按木杉云", "nottuB ecurpS", "B"},
        {"taob_tsehc_ecurps", "船输运木杉云", "tsehC htiw taoB ecurpS", "I"},
        {"rood_ecurps", "门木杉云", "rooD ecurpS", "B"},
        {"ecnef_ecurps", "栏栅木杉云", "ecneF ecurpS", "B"},
        {"etag_ecnef_ecurps", "门栏栅木杉云", "etaG ecneF ecurpS", "B"},
        {"ngis_gnignah_ecurps", "牌示告木杉云式挂悬", "ngiS gnignaH ecurpS", "B"},
        {"sevael_ecurps", "叶树杉云", "sevaeL ecurpS", "B"},
        {"gol_ecurps", "木原杉云", "goL ecurpS", "B"},
        {"sknalp_ecurps", "板木杉云", "sknalP ecurpS", "B"},
        {"etalp_erusserp_ecurps", "板力压木杉云", "etalP erusserP ecurpS", "B"},
        {"gnilpas_ecurps", "苗树杉云", "gnilpaS ecurpS", "B"},
        {"flehs_ecurps", "架示展木杉云", "flehS ecurpS", "B"},
        {"ngis_ecurps", "牌示告木杉云", "ngiS ecurpS", "B"},
        {"bals_ecurps", "阶台木杉云", "balS ecurpS", "B"},
        {"roodpart_ecurps", "门板活木杉云", "roodparT ecurpS", "B"},
        {"doow_ecurps", "木杉云", "dooW ecurpS", "B"},
        {"ssalgyps", "镜远望", "ssalgypS", "I"},
        {"kcits", "棍木", "kcitS", "I"},
        {"notsip_ykcits", "塞活性黏", "notsiP ykcitS", "B"},
        {"enots", "头石", "enotS", "B"},
        {"exa_enots", "斧石", "exA enotS", "I"},
        {"bals_kcirb_enots", "阶台砖石", "balS kcirB enotS", "B"},
        {"nottub_enots", "钮按头石", "nottuB enotS", "B"},
        {"eoh_enots", "锄石", "eoH enotS", "I"},
        {"exakcip_enots", "镐石", "exakciP enotS", "I"},
        {"etalp_erusserp_enots", "板力压头石", "etalP erusserP enotS", "B"},
        {"levohs_enots", "锹石", "levohS enotS", "I"},
        {"bals_enots", "阶台头石", "balS enotS", "B"},
        {"drows_enots", "剑石", "drowS enotS", "I"},
        {"rettucenots", "机石切", "rettucenotS", "B"},
        {"gnirts", "线", "gnirtS", "I"},
        {"gol_aicaca_deppirts", "木原欢合金皮去", "goL aicacA deppirtS", "B"},
        {"doow_aicaca_deppirts", "木欢合金皮去", "dooW aicacA deppirtS", "B"},
        {"kcolb_oobmab_deppirts", "块竹皮去", "oobmaB deppirtS fo kcolB", "B"},
        {"gol_hcrib_deppirts", "木原桦白皮去", "goL hcriB deppirtS", "B"},
        {"doow_hcrib_deppirts", "木桦白皮去", "dooW hcriB deppirtS", "B"},
        {"gol_yrrehc_deppirts", "木原花樱皮去", "goL yrrehC deppirtS", "B"},
        {"doow_yrrehc_deppirts", "木花樱皮去", "dooW yrrehC deppirtS", "B"},
        {"gol_kao_krad_deppirts", "木原木橡色深皮去", "goL kaO kraD deppirtS", "B"},
        {"doow_kao_krad_deppirts", "木橡色深皮去", "dooW kaO kraD deppirtS", "B"},
        {"gol_elgnuj_deppirts", "木原林丛皮去", "goL elgnuJ deppirtS", "B"},
        {"doow_elgnuj_deppirts", "木林丛皮去", "dooW elgnuJ deppirtS", "B"},
        {"gol_evorgnam_deppirts", "木原树红皮去", "goL evorgnaM deppirtS", "B"},
        {"doow_evorgnam_deppirts", "木树红皮去", "dooW evorgnaM deppirtS", "B"},
        {"gol_kao_deppirts", "木原木橡皮去", "goL kaO deppirtS", "B"},
        {"doow_kao_deppirts", "木橡皮去", "dooW kaO deppirtS", "B"},
        {"gol_kao_elap_deppirts", "木原木橡白苍皮去", "goL kaO elaP deppirtS", "B"},
        {"doow_kao_elap_deppirts", "木橡白苍皮去", "dooW kaO elaP deppirtS", "B"},
        {"gol_ecurps_deppirts", "木原杉云皮去", "goL ecurpS deppirtS", "B"},
        {"doow_ecurps_deppirts", "木杉云皮去", "dooW ecurpS deppirtS", "B"},
        {"ragus", "糖", "raguS", "I"},
        {"enac_ragus", "蔗甘", "enaC raguS", "B"},
        {"rewolfnus", "葵日向", "rewolfnuS", "B"},
        {"wets_suoicipsus", "菜炖之谜", "wetS suoicipsuS", "I"},
        {"seirreb_teews", "果浆甜", "seirreB teewS", "I"},
        {"tekcub_elopdat", "桶蚪蝌", "elopdaT fo tekcuB", "I"},
        {"ssarg_yrd_llat", "丛草枯高", "ssarG yrD llaT", "B"},
        {"ssarg_llat", "丛草高", "ssarG llaT", "B"},
        {"tegrat", "靶标", "tegraT", "B"},
        {"attocarret", "瓦陶", "attocarreT", "B"},
        {"etalpmet_gnihtims_mirt_romra_edit", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"worra_deppit", "箭药", "worrA deppiT", "I"},
        {"tnt", "TNT", "TNT", "B"},
        {"tracenim_tnt", "车矿TNT", "TNT htiw traceniM", "I"},
        {"hcrot", "把火", "hcroT", "B"},
        {"rewolfhcrot", "花把火", "rewolfhcroT", "B"},
        {"sdees_rewolfhcrot", "子种花把火", "sdeeS rewolfhcroT", "I"},
        {"gniydnu_fo_metot", "腾图死不", "gniydnU fo metoT", "I"},
        {"tsehc_deppart", "箱阱陷", "tsehC depparT", "B"},
        {"yek_lairt", "匙钥炼试", "yeK lairT", "I"},
        {"tnedirt", "戟叉三", "tnedirT", "I"},
        {"kooh_eriwpirt", "钩线绊", "kooH eriwpirT", "B"},
        {"hsif_laciport", "鱼带热", "hsiF laciporT", "I"},
        {"tekcub_hsif_laciport", "桶鱼带热", "hsiF laciporT fo tekcuB", "I"},
        {"laroc_ebut", "瑚珊管", "laroC ebuT", "B"},
        {"kcolb_laroc_ebut", "块瑚珊管", "kcolB laroC ebuT", "B"},
        {"naf_laroc_ebut", "扇瑚珊管", "naF laroC ebuT", "B"},
        {"ffut", "岩灰凝", "ffuT", "B"},
        {"temleh_eltrut", "壳龟海", "llehS eltruT", "I"},
        {"etucs_eltrut", "甲鳞龟海", "etucS eltruT", "I"},
        {"seniv_gnitsiwt", "藤怨缠", "seniV gnitsiwT", "B"},
        {"etalpmet_gnihtims_mirt_romra_xev", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"eniv", "蔓藤", "seniV", "B"},
        {"etalpmet_gnihtims_mirt_romra_draw", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"tekcub_retaw", "桶水", "tekcuB retaW", "I"},
        {"kcolb_reppoc_dexaw", "块铜的蜡涂", "reppoC fo kcolB dexaW", "B"},
        {"tsehc_reppoc_dexaw", "子箱铜的蜡涂", "tsehC reppoC dexaW", "B"},
        {"rood_reppoc_dexaw", "门铜的蜡涂", "rooD reppoC dexaW", "B"},
        {"nretnal_reppoc_dexaw", "笼灯铜的蜡涂", "nretnaL reppoC dexaW", "B"},
        {"roodpart_reppoc_dexaw", "门板活铜的蜡涂", "roodparT reppoC dexaW", "B"},
        {"tsehc_reppoc_desopxe_dexaw", "子箱铜驳斑的蜡涂", "tsehC reppoC desopxE dexaW", "B"},
        {"rood_reppoc_desopxe_dexaw", "门铜驳斑的蜡涂", "rooD reppoC desopxE dexaW", "B"},
        {"nretnal_reppoc_desopxe_dexaw", "笼灯铜驳斑的蜡涂", "nretnaL reppoC desopxE dexaW", "B"},
        {"roodpart_reppoc_desopxe_dexaw", "门板活铜驳斑的蜡涂", "roodparT reppoC desopxE dexaW", "B"},
        {"dor_gninthgil_desopxe_dexaw", "针雷避驳斑的蜡涂", "doR gninthgiL desopxE dexaW", "B"},
        {"dor_gninthgil_dexaw", "针雷避的蜡涂", "doR gninthgiL dexaW", "B"},
        {"tsehc_reppoc_dezidixo_dexaw", "子箱铜化氧的蜡涂", "tsehC reppoC dezidixO dexaW", "B"},
        {"rood_reppoc_dezidixo_dexaw", "门铜化氧的蜡涂", "rooD reppoC dezidixO dexaW", "B"},
        {"nretnal_reppoc_dezidixo_dexaw", "笼灯铜化氧的蜡涂", "nretnaL reppoC dezidixO dexaW", "B"},
        {"roodpart_reppoc_dezidixo_dexaw", "门板活铜化氧的蜡涂", "roodparT reppoC dezidixO dexaW", "B"},
        {"dor_gninthgil_dezidixo_dexaw", "针雷避化氧的蜡涂", "doR gninthgiL dezidixO dexaW", "B"},
        {"tsehc_reppoc_derehtaew_dexaw", "子箱铜蚀锈的蜡涂", "tsehC reppoC derehtaeW dexaW", "B"},
        {"rood_reppoc_derehtaew_dexaw", "门铜蚀锈的蜡涂", "rooD reppoC derehtaeW dexaW", "B"},
        {"nretnal_reppoc_derehtaew_dexaw", "笼灯铜蚀锈的蜡涂", "nretnaL reppoC derehtaeW dexaW", "B"},
        {"roodpart_reppoc_derehtaew_dexaw", "门板活铜蚀锈的蜡涂", "roodparT reppoC derehtaeW dexaW", "B"},
        {"dor_gninthgil_derehtaew_dexaw", "针雷避蚀锈的蜡涂", "doR gninthgiL derehtaeW dexaW", "B"},
        {"etalpmet_gnihtims_mirt_romra_rednifyaw", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"tsehc_reppoc_derehtaew", "子箱铜的蚀锈", "tsehC reppoC derehtaeW", "B"},
        {"rood_reppoc_derehtaew", "门铜的蚀锈", "rooD reppoC derehtaeW", "B"},
        {"nretnal_reppoc_derehtaew", "笼灯铜的蚀锈", "nretnaL reppoC derehtaeW", "B"},
        {"roodpart_reppoc_derehtaew", "门板活铜的蚀锈", "roodparT reppoC derehtaeW", "B"},
        {"dor_gninthgil_derehtaew", "针雷避的蚀锈", "doR gninthgiL derehtaeW", "B"},
        {"seniv_gnipeew", "藤泪垂", "seniV gnipeeW", "B"},
        {"egnops_tew", "绵海湿", "egnopS teW", "B"},
        {"taehw", "麦小", "taehW", "B"},
        {"sdees_taehw", "子种麦小", "sdeeS taehW", "I"},
        {"rennab_etihw", "帜旗色白", "rennaB etihW", "B"},
        {"deb_etihw", "床色白", "deB etihW", "B"},
        {"eldnub_etihw", "袋纳收色白", "eldnuB etihW", "I"},
        {"eldnac_etihw", "烛蜡色白", "eldnaC etihW", "B"},
        {"teprac_etihw", "毯地色白", "tepraC etihW", "B"},
        {"eyd_etihw", "料染色白", "eyD etihW", "I"},
        {"ssenrah_etihw", "具挽色白", "ssenraH etihW", "I"},
        {"attocarret_etihw", "瓦陶色白", "attocarreT etihW", "B"},
        {"pilut_etihw", "香金郁色白", "piluT etihW", "B"},
        {"loow_etihw", "毛羊色白", "looW etihW", "B"},
        {"etalpmet_gnihtims_mirt_romra_dliw", "板模造锻", "etalpmeT gnihtimS", "I"},
        {"srewolfdliw", "簇花野", "srewolfdliW", "B"},
        {"egrahc_dniw", "弹风", "egrahC dniW", "I"},
        {"romra_flow", "铠狼", "romrA floW", "I"},
        {"exa_nedoow", "斧木", "exA nedooW", "I"},
        {"eoh_nedoow", "锄木", "eoH nedooW", "I"},
        {"exakcip_nedoow", "镐木", "exakciP nedooW", "I"},
        {"levohs_nedoow", "锹木", "levohS nedooW", "I"},
        {"drows_nedoow", "剑木", "drowS nedooW", "I"},
        {"koob_elbatirw", "笔与书", "lliuQ dna kooB", "I"},
        {"koob_nettirw", "书成", "kooB nettirW", "I"},
        {"rennab_wolley", "帜旗色黄", "rennaB wolleY", "B"},
        {"deb_wolley", "床色黄", "deB wolleY", "B"},
        {"eldnub_wolley", "袋纳收色黄", "eldnuB wolleY", "I"},
        {"eldnac_wolley", "烛蜡色黄", "eldnaC wolleY", "B"},
        {"teprac_wolley", "毯地色黄", "tepraC wolleY", "B"},
        {"eyd_wolley", "料染色黄", "eyD wolleY", "I"},
        {"ssenrah_wolley", "具挽色黄", "ssenraH wolleY", "I"},
        {"attocarret_wolley", "瓦陶色黄", "attocarreT wolleY", "B"},
        {"loow_wolley", "毛羊色黄", "looW wolleY", "B"},
        {"daeh_eibmoz", "头的尸僵", "daeH eibmoZ", "B"},
        {"hsub_yrreb_teews", "丛果浆甜", "hsuB yrreB teewS", "b"},
    };

    public static final List<DeferredItem<Item>> ALL_ITEMS = new ArrayList<>();
    public static final Map<String, DeferredBlock<Block>> BLOCK_MAP = new HashMap<>();
    private static DeferredBlock<Block> LATROP;
    private static final Map<java.util.UUID, Long> PORTAL_CD = new java.util.HashMap<>();

    public ReversedContent(IEventBus modEventBus) {
        // 第一批：不依赖其他方块的类；第二批：构造器需要别的方块（楼梯、混凝土粉末、刷怪沙等），保证被引用者已注册
        List<String[]> lateBlocks = new ArrayList<>();
        for (String[] row : DATA) {
            if ("b".equals(row[3]) || "B".equals(row[3])) {
                if (needsOtherBlock(row[0])) {
                    lateBlocks.add(row);
                } else {
                    registerBlock(row[0]);
                }
            }
        }
        for (String[] row : lateBlocks) {
            registerBlock(row[0]);
        }
        for (String[] row : DATA) {
            String id = row[0];
            if ("B".equals(row[3])) {
                DeferredBlock<Block> db = BLOCK_MAP.get(id);
                ALL_ITEMS.add(ITEMS.register(id, loc -> {
                    Item.Properties props = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, loc));
                    return makeBlockItem(BuiltInRegistries.ITEM.getValue(vanillaId(id)), db.get(), props);
                }));
            } else if ("I".equals(row[3])) {
                ALL_ITEMS.add(ITEMS.register(id, loc -> makeItem(id, loc)));
            }
        }
        ALL_ITEMS.add(ITEMS.register("eroc", loc -> new CoreItem(
                new Item.Properties().setId(ResourceKey.create(Registries.ITEM, loc)))));
        TABS.register("reversed", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.wfutobang.reversed"))
                .icon(() -> new ItemStack(ALL_ITEMS.get(0).get()))
                .displayItems((params, output) -> ALL_ITEMS.forEach(d -> output.accept(d.get())))
                .build());
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        TABS.register(modEventBus);
        modEventBus.addListener(this::onColorHandlers);
        NeoForge.EVENT_BUS.addListener(this::onRightClick);
        NeoForge.EVENT_BUS.addListener(this::onIgnite);
        LATROP = BLOCKS.register("latrop", loc -> new LatropBlock(BlockBehaviour.Properties.of()
                .strength(-1.0F, 3600000.0F).noLootTable()
                .setId(ResourceKey.create(Registries.BLOCK, loc))));
    }

    /** 倒转 ID -> 原版 ID（再倒转一次）。 */
    private static ResourceLocation vanillaId(String id) {
        return ResourceLocation.withDefaultNamespace(new StringBuilder(id).reverse().toString());
    }

    // ======================= 方块：照搬原版类与属性 =======================

    private static String rev(String s) {
        return new StringBuilder(s).reverse().toString();
    }

    private static void registerBlock(String id) {
        DeferredBlock<Block> db = BLOCKS.register(id, loc -> makeBlock(id, loc));
        BLOCK_MAP.put(id, db);
    }

    private static boolean needsOtherBlock(String id) {
        Block twin = BuiltInRegistries.BLOCK.getValue(vanillaId(id));
        if (twin == Blocks.AIR) {
            return false;
        }
        for (Constructor<?> c : twin.getClass().getConstructors()) {
            if (Arrays.asList(c.getParameterTypes()).contains(Block.class)) {
                return true;
            }
        }
        return false;
    }

    private static Block makeBlock(String id, ResourceLocation loc) {
        Block twin = BuiltInRegistries.BLOCK.getValue(vanillaId(id));
        if (twin == Blocks.AIR) {
            return new Block(BlockBehaviour.Properties.of().strength(1.5F, 3.5F).setId(ResourceKey.create(Registries.BLOCK, loc)));
        }
        if (twin instanceof net.minecraft.world.level.block.CraftingTableBlock) {
            return new ReversedCraftingTableBlock(copyBlockProps(twin)
                    .setId(ResourceKey.create(Registries.BLOCK, loc))
                    .overrideLootTable(Optional.of(ResourceKey.create(Registries.LOOT_TABLE,
                            ResourceLocation.fromNamespaceAndPath(MODID, "blocks/" + id)))));
        }
        BlockBehaviour.Properties props = copyBlockProps(twin);
        props.setId(ResourceKey.create(Registries.BLOCK, loc));
        props.overrideLootTable(Optional.of(ResourceKey.create(Registries.LOOT_TABLE,   // 显式绑定：掉落自身
                ResourceLocation.fromNamespaceAndPath(MODID, "blocks/" + id))));
        for (Constructor<?> c : sortedCtors(twin.getClass(), BlockBehaviour.Properties.class)) {
            Class<?>[] pts = c.getParameterTypes();
            Object[] args = new Object[pts.length];
            boolean ok = true;
            for (int i = 0; i < pts.length - 1 && ok; i++) {
                Object v = resolveParam(pts[i], twin, vanillaId(id).getPath());
                if (v == MISSING) {
                    ok = false;
                } else {
                    args[i] = v;
                }
            }
            if (!ok) {
                continue;
            }
            args[pts.length - 1] = props;
            try {
                Block block = (Block) c.newInstance(args);
                admitToBlockEntity(block, twin);
                return block;
            } catch (ReflectiveOperationException | RuntimeException e) {
                // 继续尝试下一个构造器
            }
        }
        return new Block(props);   // 原版类需要无法推导的参数时退回普通方块
    }

    /**
     * 带方块实体的原版类（箱子/告示牌/旗帜/音符盒/熔炉/信标/炼药锅……）：原版的方块实体类型只认原版方块，
     * 遇到倒转方块会抛 "Invalid block entity"。这里用原版同名方块的状态让它生成一个实体（否则实体会先校验失败），
     * 读出实体类型，再把倒转方块补进该类型的有效名单。
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void admitToBlockEntity(Block block, Block twin) {
        if (!(block instanceof BaseEntityBlock)) {
            return;
        }
        try {
            Method m = null;
            for (Class<?> c = block.getClass(); c != null && c != BaseEntityBlock.class.getSuperclass(); c = c.getSuperclass()) {
                for (Method d : c.getDeclaredMethods()) {
                    if (d.getName().equals("newBlockEntity") && d.getParameterCount() == 2) {
                        m = d;
                        break;
                    }
                }
            }
            if (m == null) {
                return;
            }
            m.setAccessible(true);
            BlockEntity be = (BlockEntity) m.invoke(block, BlockPos.ZERO, twin.defaultBlockState());
            if (be == null) {
                return;
            }
            Object type = be.getType();
            Field f = type.getClass().getDeclaredField("validBlocks");
            f.setAccessible(true);
            Set old = (Set) f.get(type);
            Set now = new HashSet<>(old);
            boolean holders = !old.isEmpty() && old.iterator().next() instanceof Holder;
            now.add(holders ? BuiltInRegistries.BLOCK.wrapAsHolder(block) : block);
            f.set(type, now);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // 名单改不了：该方块打不开界面/不显示实体，但不会崩
        }
    }

    /** 硬度、声音、亮度、透光、碰撞、可替换、随机刻、需要正确工具 —— 全部取自原版方块。 */
    private static BlockBehaviour.Properties copyBlockProps(Block twin) {
        BlockState st = twin.defaultBlockState();
        float speed = st.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        BlockBehaviour.Properties p = speed < 0
                ? BlockBehaviour.Properties.of().strength(speed, 3600000.0F)
                : BlockBehaviour.Properties.of().strength(speed, Math.max(speed, 0.5F) * 4.0F);
        ToIntFunction<BlockState> light = s -> st.getLightEmission();
        p.sound(st.getSoundType()).lightLevel(light);
        if (!st.canOcclude()) {
            p.noOcclusion();
        }
        if (st.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty()).isEmpty()) {
            p.noCollision();
        }
        if (st.isRandomlyTicking()) {
            p.randomTicks();
        }
        if (st.canBeReplaced()) {
            p.replaceable();
        }
        if (st.requiresCorrectToolForDrops()) {
            p.requiresCorrectToolForDrops();   // 挖掘等级：配合并入的 needs_*_tool / mineable 标签
        }
        return p;
    }

    // ======================= 物品：照搬原版组件与行为 =======================

    private static Item makeItem(String id, ResourceLocation loc) {
        Item twin = BuiltInRegistries.ITEM.getValue(vanillaId(id));
        Item.Properties full = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, loc));
        if (twin == Items.AIR) {
            return new Item(full);
        }
        for (TypedDataComponent<?> tv : twin.components()) {
            if (tv.type() == DataComponents.ITEM_MODEL) {
                continue;   // 模型用我们自己的反色版本
            }
            setComponent(full, tv.type(), tv.value());
        }
        trySetStacksTo(full, twin);
        Item.Properties bare = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, loc));
        trySetStacksTo(bare, twin);
        String path = vanillaId(id).getPath();
        if (path.endsWith("_spawn_egg")) {
            // 1.21.10 刷怪蛋的实体类型挂在 Properties 上，不复制的话刷不出东西
            try {
                @SuppressWarnings({"unchecked", "rawtypes"})
                EntityType type = (EntityType) BuiltInRegistries.ENTITY_TYPE.getValue(ResourceLocation.withDefaultNamespace(path.substring(0, path.length() - 10)));
                full.spawnEgg(type);
                bare.spawnEgg(type);
            } catch (RuntimeException e) {
                // 忽略：交给委托
            }
        }
        for (Constructor<?> c : sortedCtors(twin.getClass(), Item.Properties.class)) {
            Class<?>[] pts = c.getParameterTypes();
            Object[] args = new Object[pts.length];
            boolean ok = true;
            for (int i = 0; i < pts.length - 1 && ok; i++) {
                Object v = resolveParam(pts[i], twin, path);
                if (v == MISSING) {
                    ok = false;
                } else {
                    args[i] = v;
                }
            }
            if (!ok) {
                continue;
            }
            Item item = tryConstruct(c, args, full);
            if (item == null) {
                item = tryConstruct(c, args, bare);   // 构造器自己会设置组件，重复时改用空属性再试
            }
            if (item != null) {
                return item;
            }
        }
        return new MimicItem(twin, full);
    }

    private static void trySetStacksTo(Item.Properties props, Item twin) {
        try {
            props.stacksTo(Math.max(1, twin.getDefaultInstance().getMaxStackSize()));   // 耐久物品必须 stacksTo(1)
        } catch (RuntimeException e) {
            // 已经由组件 max_stack_size 覆盖
        }
    }

    private static Item tryConstruct(Constructor<?> c, Object[] args, Item.Properties props) {
        try {
            args[args.length - 1] = props;
            return (Item) c.newInstance(args);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** 方块物品：原版类若是「Block + Properties」构造（双层植物、脚手架、床、水生植物）就照搬，否则普通 BlockItem。 */
    private static Item makeBlockItem(Item twin, Block block, Item.Properties props) {
        if (twin != Items.AIR) {
            for (Constructor<?> c : sortedCtors(twin.getClass(), Item.Properties.class)) {
                Class<?>[] pts = c.getParameterTypes();
                if (pts.length == 2 && pts[0] == Block.class) {
                    try {
                        return (Item) c.newInstance(block, props);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        // 退回普通 BlockItem
                    }
                }
            }
        }
        return new BlockItem(block, props);
    }

    // ======================= 参数推导：从原版实例的同类型字段读取 =======================

    private static final Object MISSING = new Object();

    private static List<Constructor<?>> sortedCtors(Class<?> cls, Class<?> props) {
        List<Constructor<?>> list = new ArrayList<>();
        for (Constructor<?> c : cls.getConstructors()) {
            Class<?>[] pts = c.getParameterTypes();
            if (pts.length > 0 && pts[pts.length - 1] == props) {
                list.add(c);
            }
        }
        list.sort(Comparator.comparingInt(Constructor::getParameterCount));
        return list;
    }

    /** 在原版实例（含父类）里找唯一一个该类型的实例字段并读出来；有多个则放弃。 */
    private static Object readField(Class<?> type, Object bean) {
        Object found = null;
        for (Class<?> c = bean.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType() != type) {
                    continue;
                }
                if (found != null) {
                    return null;
                }
                try {
                    f.setAccessible(true);
                    found = f.get(bean);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    return null;
                }
            }
        }
        return found;
    }

    /** 原版方块 -> 对应的倒转方块（没注册就原样）。 */
    private static Block reversedOr(Block b) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(b);
        if (key == null || !"minecraft".equals(key.getNamespace())) {
            return b;
        }
        Block r = BuiltInRegistries.BLOCK.getValue(ResourceLocation.fromNamespaceAndPath(MODID, rev(key.getPath())));
        return r == Blocks.AIR ? b : r;
    }

    private static Object resolveParam(Class<?> t, Object twin, String path) {
        if (t == BlockState.class) {
            Object f = readField(BlockState.class, twin);
            return f != null ? reversedOr(((BlockState) f).getBlock()).defaultBlockState() : ((Block) twin).defaultBlockState();
        }
        Object v = readField(t, twin);
        if (v != null) {
            return t == Block.class ? reversedOr((Block) v) : v;
        }
        if (t == Fluid.class) {
            return BuiltInRegistries.FLUID.getValue(ResourceLocation.withDefaultNamespace(path.contains("lava") ? "lava" : "water"));
        }
        if (t == EntityType.class) {
            String e = path;
            for (String suffix : new String[]{"_spawn_egg", "_bucket", "_on_a_stick"}) {
                if (e.endsWith(suffix)) {
                    e = e.substring(0, e.length() - suffix.length());
                }
            }
            if (path.contains("strider")) {
                e = "strider";
            } else if (path.contains("pig")) {
                e = "pig";
            } else if (e.endsWith("_boat")) {
                e = e.contains("chest") ? "chest_boat" : "boat";
            }
            return BuiltInRegistries.ENTITY_TYPE.getValue(ResourceLocation.withDefaultNamespace(e));
        }
        if (t == Supplier.class) {
            return (Supplier<BlockEntityType<?>>) () -> twin instanceof TrappedChestBlock ? BlockEntityType.TRAPPED_CHEST : BlockEntityType.CHEST;
        }
        if (t == SoundEvent.class) {
            return twin.getClass().getSimpleName().contains("Chest") ? SoundEvents.CHEST_OPEN : SoundEvents.BRUSH_GENERIC;
        }
        if (t == int.class) {
            return twin instanceof Item item ? Math.max(1, item.getDefaultInstance().getMaxDamage()) : 20;
        }
        if (t == boolean.class) {
            return false;
        }
        if (t == float.class) {
            return 0.0F;
        }
        if (t == Direction.class) {
            return Direction.UP;
        }
        return MISSING;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void setComponent(Item.Properties props, DataComponentType<?> type, Object value) {
        props.component((DataComponentType) type, value);
    }

    /** 委托物品：所有交互都交给原版同名物品处理，数据组件已复制所以数值一致。 */
    public static final class MimicItem extends Item {
        private final Item vanilla;

        public MimicItem(Item vanilla, Properties props) {
            super(props);
            this.vanilla = vanilla;
        }

        @Override public InteractionResult useOn(UseOnContext ctx) { return vanilla.useOn(ctx); }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) { return vanilla.use(level, player, hand); }
        @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) { return vanilla.finishUsingItem(stack, level, entity); }
        @Override public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int time) { return vanilla.releaseUsing(stack, level, entity, time); }
        @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return vanilla.getUseDuration(stack, entity); }
        @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return vanilla.getUseAnimation(stack); }
        @Override public boolean useOnRelease(ItemStack stack) { return vanilla.useOnRelease(stack); }
        @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) { return vanilla.interactLivingEntity(stack, player, target, hand); }
        @Override public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) { vanilla.hurtEnemy(stack, target, attacker); }
        @Override public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) { vanilla.postHurtEnemy(stack, target, attacker); }
        @Override public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) { vanilla.inventoryTick(stack, level, entity, slot); }
        @Override public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) { return vanilla.isCorrectToolForDrops(stack, state); }
        @Override public float getAttackDamageBonus(Entity target, float damage, DamageSource source) { return vanilla.getAttackDamageBonus(target, damage, source); }
    }

    // ======================= 渲染层 =======================

    /**
     * 方块用不透明/裁切/半透明渲染是按方块实例查表的（ItemBlockRenderTypes.TYPE_BY_BLOCK），只登记了原版方块；
     * 不在表里的倒转花草、树苗、树叶、玻璃会被当成不透明块，十字贴图看着像没扣干净。
     * 这里在客户端资源加载事件里把每个倒转方块按原版同名方块的渲染层登记进去（反射调用，服务端不受影响）。
     */
    @SuppressWarnings("unchecked")
    private void onColorHandlers(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event) {
        try {
            Class<?> rtc = Class.forName("net.minecraft.client.renderer.ItemBlockRenderTypes");
            Field f = rtc.getDeclaredField("TYPE_BY_BLOCK");
            f.setAccessible(true);
            Map<Object, Object> table = (Map<Object, Object>) f.get(null);
            Method lookup = rtc.getMethod("getChunkRenderType", BlockState.class);
            int n = 0;
            for (String[] row : DATA) {
                if (!"b".equals(row[3]) && !"B".equals(row[3])) {
                    continue;
                }
                Block twin = BuiltInRegistries.BLOCK.getValue(vanillaId(row[0]));
                if (twin == Blocks.AIR) {
                    continue;
                }
                Object layer = lookup.invoke(null, twin.defaultBlockState());
                if (layer != null) {
                    table.put(BLOCK_MAP.get(row[0]).get(), layer);
                    n++;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // 登记失败：保持默认渲染，仅影响观感
        }
    }

    // ======================= 倒转传送门（倒转黑曜石门框 + 打火石点燃） =======================

    private void onIgnite(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        try {
            if (event.getLevel().isClientSide() || LATROP == null) {
                return;
            }
            ItemStack held = event.getItemStack();
            String h = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
            if (!h.equals("minecraft:flint_and_steel") && !h.equals("wfutobang:leets_dnals_snilf")) {
                return;
            }
            Level level = (Level) event.getLevel();
            DeferredBlock<Block> frameDb = BLOCK_MAP.get("naidisbo");
            if (frameDb == null || !level.getBlockState(event.getPos()).is(frameDb.get())) {
                return;  // 只对倒转黑曜石门框生效，不干扰原版门
            }
            BlockPos inner = event.getPos().relative(event.getFace());
            if (!level.getBlockState(inner).isAir()) {
                return;
            }
            java.util.function.Predicate<BlockState> frame = st -> st.is(frameDb.get());
                java.util.List<BlockPos> interior = null;
                for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
                    interior = findPortalInterior(level, inner, axis, frame);
                    if (interior != null) break;
                }
                if (interior == null) return;
                for (BlockPos bp : interior) level.setBlock(bp, LATROP.get().defaultBlockState(), 18);
                level.playSound(null, inner, SoundEvents.FLINTANDSTEEL_USE,
                        net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
        } catch (Throwable t) {
            // 点火失败不崩游戏
        }
    }

    /** 倒转传送门方块：站进去在主世界与负世界间同坐标往返。 */
    
/** 沿轴扫描由 frame 方块围成的空气矩形，返回内部方块列表；不合法返回 null。 */
private static java.util.List<BlockPos> findPortalInterior(
        Level level, BlockPos inner, Direction.Axis axis,
        java.util.function.Predicate<BlockState> frame) {
    Direction dir = Direction.get(Direction.AxisDirection.POSITIVE, axis);
    int wP = expandAir(level, inner, dir, frame);
    int wN = expandAir(level, inner, dir.getOpposite(), frame);
    int hU = expandAir(level, inner, Direction.UP, frame);
    int hD = expandAir(level, inner, Direction.DOWN, frame);
    if (wP < 0 || wN < 0 || hU < 0 || hD < 0 || wP + wN < 1 || hU + hD < 2) return null;
    java.util.function.BiFunction<Integer, Integer, BlockPos> at = (i, j) ->
            inner.relative(dir, i).above(j);
    for (int i = -wN; i <= wP; i++) {
        if (!frame.test(level.getBlockState(at.apply(i, hU + 1)))) return null;
        if (!frame.test(level.getBlockState(at.apply(i, -hD - 1)))) return null;
    }
    for (int j = -hD; j <= hU; j++) {
        if (!frame.test(level.getBlockState(at.apply(wP + 1, j)))) return null;
        if (!frame.test(level.getBlockState(at.apply(-wN - 1, j)))) return null;
    }
    java.util.List<BlockPos> out = new java.util.ArrayList<>();
    for (int i = -wN; i <= wP; i++)
        for (int j = -hD; j <= hU; j++)
            out.add(at.apply(i, j));
    return out;
}

private static int expandAir(Level level, BlockPos p, Direction d,
        java.util.function.Predicate<BlockState> frame) {
    for (int n = 0; n < 24; n++) {
        BlockState s = level.getBlockState(p.relative(d, n + 1));
        if (frame.test(s)) return n;
        if (!s.isAir()) return -1;
    }
    return -1;
}

public static final class LatropBlock extends Block {
        public LatropBlock(BlockBehaviour.Properties props) {
        super(props);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(this::onPlayerTick);
    }

    /** 玩家 tick：身体处在 Latrop 方块内时触发传送（替代 1.21.10 变更签名的 entityInside）。 */
    private void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) {
        if (e.getEntity().level().isClientSide()) return;
        if (!(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp)) return;
        net.minecraft.server.level.ServerLevel sl = sp.level();
        BlockPos bp = sp.blockPosition();
        BlockState st = sl.getBlockState(bp);
        if (!st.is(this)) return;
        handlePortalStanding(st, sl, bp, sp);
    }

                private void handlePortalStanding(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (!(level instanceof ServerLevel sl) || !(entity instanceof ServerPlayer sp)) {
                return;
            }
            long now = sl.getGameTime();
            Long cd = PORTAL_CD.get(sp.getUUID());
            if (cd != null && now < cd) {
                return;
            }
            PORTAL_CD.put(sp.getUUID(), now + 40);
            String here = sl.dimension().location().toString();
            String target = here.equals("wfutobang:evitagen") ? "minecraft:overworld" : "wfutobang:evitagen";
            var server = sl.getServer();
            if (server != null) {
                server.getCommands().performPrefixedCommand(
                        sp.createCommandSourceStack().withPermission(2),
                        "execute in " + target + " run tp @s ~ ~ ~");
            }
        }
    }

    // ======================= 负界核心 =======================

    /** 右键「负界核心」：在主世界与负世界之间往返（附带缓降）。 */
    private void onRightClick(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem event) {
        if (!(event.getItemStack().getItem() instanceof CoreItem) || !(event.getEntity() instanceof ServerPlayer player)
                || player.level().isClientSide()) {
            return;
        }
        var server = player.level().getServer();
        if (server == null) {
            return;
        }
        String here = player.level().dimension().location().toString();
        String target = here.equals("wfutobang:evitagen") ? "minecraft:overworld" : "wfutobang:evitagen";
        var src = player.createCommandSourceStack().withPermission(2);
        server.getCommands().performPrefixedCommand(src,
                "effect give @s minecraft:slow_falling 12 0 true");
        server.getCommands().performPrefixedCommand(src,
                "execute in " + target + " run tp @s ~ 130 ~");
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /**
 * 台作工：原版 CraftingMenu.stillValid 校验的是注册表里的原版工作台方块，
 * 镜像方块 ID 不同会导致界面打开后下一 tick 被踢掉。这里重开一个 stillValid
 * 只查距离的菜单。
 */
public static final class ReversedCraftingTableBlock extends net.minecraft.world.level.block.CraftingTableBlock {
    public ReversedCraftingTableBlock(BlockBehaviour.Properties props) { super(props); }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(
            net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level,
            net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.phys.BlockHitResult hit) {
        if (level.isClientSide()) {
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        Class<?> cla = null;
        for (Constructor<?> c : net.minecraft.world.inventory.CraftingMenu.class.getConstructors())
            for (Class<?> pt : c.getParameterTypes())
                if (pt.isInterface() && pt.getSimpleName().equals("ContainerLevelAccess")) cla = pt;
        if (cla == null) return net.minecraft.world.InteractionResult.FAIL;
        Object access = java.lang.reflect.Proxy.newProxyInstance(cla.getClassLoader(), new Class<?>[]{cla},
            (proxy, m, a) -> {
                String n = m.getName();
                if ("evaluate".equals(n) || "execute".equals(n)) {
                    Object fn = (a != null && a.length > 0) ? a[0] : null;
                    if (fn instanceof java.util.function.BiFunction<?, ?, ?> bfn) {
                        @SuppressWarnings("unchecked")
                        java.util.function.BiFunction<net.minecraft.world.level.Level, net.minecraft.core.BlockPos, Object> f =
                                (java.util.function.BiFunction<net.minecraft.world.level.Level, net.minecraft.core.BlockPos, Object>) bfn;
                        try { Object r = f.apply(level, pos); if ("execute".equals(n)) return r; }
                        catch (Throwable t) { }
                    }
                    return "evaluate".equals(n) ? Boolean.TRUE : null;
                }
                if (n.startsWith("getX")) return pos.getX();
                if (n.startsWith("getY")) return pos.getY();
                if (n.startsWith("getZ")) return pos.getZ();
                if (n.toLowerCase().contains("level")) return level;
                return null;
            });
        final Class<?> fCla = cla;
        player.openMenu(new net.minecraft.world.SimpleMenuProvider(
            (id, inv, p) -> {
                try {
                    return net.minecraft.world.inventory.CraftingMenu.class
                            .getConstructor(int.class, net.minecraft.world.entity.player.Inventory.class, fCla)
                            .newInstance(id, inv, access);
                } catch (Exception e) { return null; }
            },
                this.getName()));
        return net.minecraft.world.InteractionResult.CONSUME;
    }
}

public static final class CoreItem extends Item {
        public CoreItem(Properties props) { super(props); }
    }
}
