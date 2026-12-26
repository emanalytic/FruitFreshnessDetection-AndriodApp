package com.eman.fruitfreshness.data.model

/**
 * Editable fruit label shown in Result, History filters, admin scan filters and Help's fruit guide.
 * The bundled model detects Fresh/Rotten only, so these are user/admin-managed labels,
 * not model-recognised classes.
 */
data class FruitTypeInfo(
    val name: String,
    val freshSigns: String = "",
    val rottenSigns: String = "",
    val storageTip: String = "",
    val imageKey: String? = null
)

/** Admin-managed display definition for a result category. */
data class FreshnessCategoryInfo(
    val key: String, // "Fresh", "Rotten", "Uncertain" (model output keys stay fixed)
    val displayName: String,
    val description: String = "",
    val recommendation: String = "",
    val colorToken: String = "green" // green | red | amber | blue
)

val DEFAULT_FRUIT_TYPES: List<FruitTypeInfo> = listOf(
    FruitTypeInfo(
        name = "Apples",
        freshSigns = "Firm, smooth skin with no soft spots or bruises.",
        rottenSigns = "Soft or mushy patches, dark bruising, fermented smell.",
        storageTip = "Keep in the fridge crisper drawer; use within 3–4 weeks.",
        imageKey = "apple"
    ),
    FruitTypeInfo(
        name = "Banana",
        freshSigns = "Bright yellow with slight green tips and no large black patches.",
        rottenSigns = "Mostly brown/black peel, leaking liquid, sour odour.",
        storageTip = "Store at room temperature; refrigerate once ripe to slow browning.",
        imageKey = "banana"
    ),
    FruitTypeInfo(
        name = "Bitter Gourd",
        freshSigns = "Firm, dark green with crisp ridges and no yellowing.",
        rottenSigns = "Yellow/orange spots, soft spots, wrinkled or slimy surface.",
        storageTip = "Refrigerate unwashed in a paper bag and use within 4–5 days.",
        imageKey = null
    ),
    FruitTypeInfo(
        name = "Capsicum",
        freshSigns = "Glossy, taut skin and a firm stem; bright even colour.",
        rottenSigns = "Wrinkled or sunken skin, soft spots, mould near the stem.",
        storageTip = "Keep dry in the fridge crisper; use within 1–2 weeks.",
        imageKey = "capsicum"
    ),
    FruitTypeInfo(
        name = "Oranges",
        freshSigns = "Heavy for its size, firm and evenly coloured with fresh-smelling peel.",
        rottenSigns = "Soft or spongy areas, mould on peel, dry or shrivelled skin.",
        storageTip = "Refrigerate for longer storage; keep away from heat.",
        imageKey = "orange"
    ),
    FruitTypeInfo(
        name = "Tomato",
        freshSigns = "Firm with smooth, glossy skin and a green stem.",
        rottenSigns = "Soft or water-soaked patches, split skin, mould or sour smell.",
        storageTip = "Store stem-side down at room temperature until ripe.",
        imageKey = "tomato"
    ),
    FruitTypeInfo(
        name = "Other",
        freshSigns = "Choose firm produce with intact skin and no unusual odour.",
        rottenSigns = "Look for mould, soft spots, discolouration or leaking.",
        storageTip = "Follow the storage advice for the specific fruit or vegetable.",
        imageKey = null
    )
)

val DEFAULT_CATEGORIES: List<FreshnessCategoryInfo> = listOf(
    FreshnessCategoryInfo(
        key = "Fresh",
        displayName = "Fresh",
        description = "The model's estimate indicates the item looks fresh.",
        recommendation = "This item looks good to use. Wash before eating and store it properly.",
        colorToken = "green"
    ),
    FreshnessCategoryInfo(
        key = "Rotten",
        displayName = "Rotten",
        description = "The model's estimate indicates the item shows signs of spoilage.",
        recommendation = "This item may be past its best. Do not eat; discard it safely and check nearby produce.",
        colorToken = "red"
    ),
    FreshnessCategoryInfo(
        key = "Uncertain",
        displayName = "Uncertain",
        description = "The model could not give a clear Fresh or Rotten result.",
        recommendation = "Try a clearer photo with one item in good light.",
        colorToken = "amber"
    )
)

/** Case-insensitive lookup so admin-edited display labels can be resolved by the fixed result keys. */
fun List<FreshnessCategoryInfo>.categoryFor(key: String): FreshnessCategoryInfo? =
    firstOrNull { it.key.equals(key, ignoreCase = true) }
