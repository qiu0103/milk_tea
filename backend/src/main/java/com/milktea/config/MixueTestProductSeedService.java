package com.milktea.config;

import com.milktea.domain.Product;
import com.milktea.domain.ProductOptionGroup;
import com.milktea.domain.ProductOptionValue;
import com.milktea.domain.ProductShelfStatus;
import com.milktea.repository.ProductRepository;
import com.milktea.service.BranchCatalogService;
import com.milktea.service.ProductTagService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MixueTestProductSeedService {

    private enum OptionProfile {
        /** 饮品：甜度 + 冰量 */
        DRINK,
        /** 咖啡：甜度 + 温度 */
        COFFEE,
        /** 冰淇淋/圣代：温度 */
        ICE_CREAM
    }

    private record SeedProduct(
            String name,
            BigDecimal price,
            String description,
            int prepSeconds,
            String imageUrl,
            OptionProfile optionProfile,
            List<String> tagCodes
    ) {}

    /** 与 {@code data/uploads} 中已有文件对应，按品类复用（须在 CATALOG 之前声明）。 */
    private static final String[] UPLOAD_IMAGES = {
            "/uploads/58c1237d-1c96-494e-831e-15951cbbec41.jpg",
            "/uploads/776b213e-6171-4d65-951f-5e5eccb50396.jpg",
            "/uploads/b2fac930-5321-445d-a05e-3db697108d7b.jpg",
            "/uploads/cb60ded5-9d43-4fa8-9a9c-5a2334d15f10.jpg",
            "/uploads/e18b4d59-efc3-42d4-b606-aaecb70cfd32.webp"
    };

    private static final List<SeedProduct> CATALOG = List.of(
            new SeedProduct("冰鲜柠檬水", bd("4.00"), "鲜切柠檬片搭配纯净水，清爽解腻，蜜雪招牌。", 90,
                    img(0), OptionProfile.DRINK, tags("fruit_tea", "iced", "budget", "lemon", "signature")),
            new SeedProduct("珍珠奶茶", bd("6.00"), "经典红茶底配 Q 弹珍珠，香甜顺滑。", 120,
                    img(1), OptionProfile.DRINK, tags("milk_tea", "iced", "standard")),
            new SeedProduct("黑糖珍珠奶茶", bd("7.00"), "黑糖挂壁，焦香浓郁，珍珠软糯有嚼劲。", 120,
                    img(1), OptionProfile.DRINK, tags("milk_tea", "iced", "standard", "signature")),
            new SeedProduct("三拼霸霸奶茶", bd("8.00"), "珍珠、布丁、椰果三拼，料足量大。", 150,
                    img(1), OptionProfile.DRINK, tags("milk_tea", "iced", "standard")),
            new SeedProduct("厚芋泥芋圆奶", bd("9.00"), "绵密芋泥搭配软糯芋圆，奶香十足。", 150,
                    img(1), OptionProfile.DRINK, tags("milk_tea", "iced", "premium")),
            new SeedProduct("四季春茶", bd("4.00"), "原叶四季春，清香回甘，轻负担纯茶。", 60,
                    img(0), OptionProfile.DRINK, tags("pure_tea", "room", "budget", "low_calorie")),
            new SeedProduct("芝士奶盖四季春", bd("9.00"), "咸香芝士奶盖配四季春茶，层次丰富。", 120,
                    img(1), OptionProfile.DRINK, tags("milk_tea", "iced", "premium")),
            new SeedProduct("棒打鲜橙", bd("6.00"), "整颗鲜橙现捣，果香浓郁，维 C 满满。", 120,
                    img(2), OptionProfile.DRINK, tags("fruit_tea", "iced", "standard", "signature")),
            new SeedProduct("满杯百香果", bd("7.00"), "百香果酸爽，夏日解渴首选。", 120,
                    img(2), OptionProfile.DRINK, tags("fruit_tea", "iced", "standard", "low_calorie")),
            new SeedProduct("杨枝甘露", bd("8.00"), "芒果、西柚、椰奶经典搭配，港式风味。", 150,
                    img(2), OptionProfile.DRINK, tags("fruit_tea", "iced", "standard", "mango", "signature")),
            new SeedProduct("草莓啵啵", bd("8.00"), "草莓果酱配脆啵啵，酸甜可口。", 120,
                    img(2), OptionProfile.DRINK, tags("fruit_tea", "iced", "standard")),
            new SeedProduct("桃桃摇摇奶昔", bd("7.00"), "水蜜桃风味奶昔，摇匀后口感更佳。", 120,
                    img(1), OptionProfile.DRINK, tags("milk_tea", "iced", "standard", "peach")),
            new SeedProduct("草莓摇摇奶昔", bd("7.00"), "草莓果酱奶昔，冰沙质感，少女最爱。", 120,
                    img(1), OptionProfile.DRINK, tags("milk_tea", "iced", "standard")),
            new SeedProduct("雪顶咖啡", bd("6.00"), "美式咖啡配轻盈雪顶，苦甜平衡。", 90,
                    img(3), OptionProfile.COFFEE, tags("coffee", "iced", "standard")),
            new SeedProduct("奥利奥雪顶咖啡", bd("7.00"), "奥利奥碎配雪顶咖啡，层次丰富。", 90,
                    img(3), OptionProfile.COFFEE, tags("coffee", "iced", "standard")),
            new SeedProduct("椰椰拿铁", bd("9.00"), "生椰配浓缩咖啡，丝滑顺口。", 90,
                    img(3), OptionProfile.COFFEE, tags("coffee", "iced", "premium")),
            new SeedProduct("葡萄冰美式", bd("7.00"), "葡萄果香中和美式苦感，清爽提神。", 90,
                    img(3), OptionProfile.COFFEE, tags("coffee", "iced", "standard", "grape")),
            new SeedProduct("芒果大圣代", bd("6.00"), "芒果酱淋面圣代，冰雪王国招牌甜品。", 60,
                    img(4), OptionProfile.ICE_CREAM, tags("snack", "iced", "standard", "mango")),
            new SeedProduct("草莓大圣代", bd("6.00"), "草莓果酱圣代，酸甜冰爽。", 60,
                    img(4), OptionProfile.ICE_CREAM, tags("snack", "iced", "standard")),
            new SeedProduct("摩天脆脆", bd("2.00"), "经典脆筒冰淇淋，性价比之王。", 45,
                    img(4), OptionProfile.ICE_CREAM, tags("snack", "iced", "budget"))
    );

    private final ProductRepository productRepository;
    private final BranchCatalogService branchCatalogService;
    private final ProductTagService productTagService;

    public MixueTestProductSeedService(
            ProductRepository productRepository,
            BranchCatalogService branchCatalogService,
            ProductTagService productTagService
    ) {
        this.productRepository = productRepository;
        this.branchCatalogService = branchCatalogService;
        this.productTagService = productTagService;
    }

    @Transactional
    public SeedResult seedAndSync() {
        int purged = purgeGarbledCatalogDuplicates();
        int created = 0;
        int enriched = 0;
        int tagged = 0;
        for (SeedProduct seed : CATALOG) {
            var existing = productRepository.findFirstByNameAndDeletedFalse(seed.name());
            if (existing.isEmpty()) {
                Product p = newProductFromSeed(seed);
                productRepository.save(p);
                branchCatalogService.ensureProductRowsForEveryBranch(p);
                created++;
                tagged++;
            } else {
                Product p = existing.get();
                boolean enrichChanged = enrichCatalogProduct(p, seed);
                if (enrichChanged) {
                    enriched++;
                }
                boolean tagChanged = false;
                if (p.getTags().isEmpty()) {
                    productTagService.replaceTagsOnProductByCodes(p, seed.tagCodes());
                    tagged++;
                    tagChanged = true;
                }
                if (enrichChanged || tagChanged) {
                    productRepository.save(p);
                }
            }
        }
        int synced = 0;
        for (Product p : productRepository.findByDeletedFalse()) {
            branchCatalogService.ensureProductRowsForEveryBranch(p);
            synced++;
        }
        return new SeedResult(created, enriched, synced, tagged, purged);
    }

    /**
     * Windows 下若未配置 {@code spring.sql.init.encoding=UTF-8}，SQL 种子脚本会把 UTF-8 中文按系统默认编码
     * 写入库中；此处按价格+制作时长软删乱码副本，再由下方幂等种子补全正确名称。
     */
    private int purgeGarbledCatalogDuplicates() {
        Set<String> catalogNames = CATALOG.stream().map(SeedProduct::name).collect(Collectors.toSet());
        int purged = 0;
        for (SeedProduct seed : CATALOG) {
            List<Product> matches =
                    productRepository.findByPriceAndPrepSecondsAndDeletedFalse(seed.price(), seed.prepSeconds());
            List<Product> garbled =
                    matches.stream().filter(p -> !catalogNames.contains(p.getName())).toList();
            if (garbled.isEmpty()) {
                continue;
            }
            boolean hasCanonical = matches.stream().anyMatch(p -> catalogNames.contains(p.getName()));
            if (hasCanonical) {
                for (Product p : garbled) {
                    p.setDeleted(true);
                    productRepository.save(p);
                    purged++;
                }
                continue;
            }
            Product keep = garbled.stream().min(Comparator.comparing(Product::getId)).orElseThrow();
            keep.setName(seed.name());
            keep.setDescription(seed.description());
            productRepository.save(keep);
            purged++;
            for (Product p : garbled) {
                if (!p.getId().equals(keep.getId())) {
                    p.setDeleted(true);
                    productRepository.save(p);
                    purged++;
                }
            }
        }
        return purged;
    }

    private Product newProductFromSeed(SeedProduct seed) {
        Product p = new Product();
        p.setName(seed.name());
        p.setPrice(seed.price());
        p.setDescription(seed.description());
        p.setImageUrl(seed.imageUrl());
        p.setShelfStatus(ProductShelfStatus.ON_SHELF);
        p.setInventory(200);
        p.setDailyInventory(200);
        p.setPrepSeconds(seed.prepSeconds());
        p.setDeleted(false);
        applyOptionProfile(p, seed.optionProfile());
        productTagService.replaceTagsOnProductByCodes(p, seed.tagCodes());
        return p;
    }

    /** 已存在但缺图或缺规格的种子商品，补全展示数据。 */
    private boolean enrichCatalogProduct(Product p, SeedProduct seed) {
        boolean changed = false;
        if (p.getImageUrl() == null || p.getImageUrl().isBlank()) {
            p.setImageUrl(seed.imageUrl());
            changed = true;
        }
        if (p.getOptionGroups().isEmpty()) {
            applyOptionProfile(p, seed.optionProfile());
            changed = true;
        }
        return changed;
    }

    private static void applyOptionProfile(Product p, OptionProfile profile) {
        p.getOptionGroups().clear();
        switch (profile) {
            case DRINK -> {
                addOptionGroup(p, 0, "甜度", labels("正常糖", "七分糖", "五分糖", "三分糖", "不额外加糖"));
                addOptionGroup(p, 1, "冰量", labels("正常冰", "少冰", "常温", "温热"));
            }
            case COFFEE -> {
                addOptionGroup(p, 0, "甜度", labels("正常糖", "七分糖", "五分糖", "三分糖", "不额外加糖"));
                addOptionGroup(p, 1, "温度", labels("冰", "少冰", "常温", "热"));
            }
            case ICE_CREAM -> addOptionGroup(p, 0, "温度", labels("标准冰", "少冰", "常温"));
            default -> throw new IllegalArgumentException("unknown profile: " + profile);
        }
    }

    private static void addOptionGroup(Product p, int groupOrder, String name, List<String> valueLabels) {
        ProductOptionGroup g = new ProductOptionGroup();
        g.setProduct(p);
        g.setName(name);
        g.setSortOrder(groupOrder);
        for (int i = 0; i < valueLabels.size(); i++) {
            ProductOptionValue v = new ProductOptionValue();
            v.setGroup(g);
            v.setLabel(valueLabels.get(i));
            v.setSortOrder(i);
            g.getValues().add(v);
        }
        p.getOptionGroups().add(g);
    }

    private static List<String> labels(String... items) {
        return List.of(items);
    }

    private static String img(int index) {
        return UPLOAD_IMAGES[Math.floorMod(index, UPLOAD_IMAGES.length)];
    }

    public record SeedResult(int created, int enriched, int synced, int tagged, int purged) {}

    private static List<String> tags(String... codes) {
        return List.of(codes);
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}