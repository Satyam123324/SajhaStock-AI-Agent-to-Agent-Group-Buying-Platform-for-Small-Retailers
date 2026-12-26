package com.sajhastock.service;

import com.sajhastock.dto.OrderDtos.ParsedLine;
import com.sajhastock.entity.Product;
import com.sajhastock.repository.ProductRepository;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight rule-based parser that converts a free-form voice/text transcript into structured
 * order lines. It is intentionally vernacular-friendly: it understands common Hindi words for
 * quantities and products (e.g. "50 kilo cheeni", "20 litre tel", "2 peti biscuit") in addition
 * to English. In production this is where a full speech-to-text + NER pipeline would plug in;
 * the same {@link ParsedLine} contract keeps the rest of the system unchanged.
 */
@Component
public class NlpOrderParser {

    /** Maps spoken product aliases (English + Hindi) to canonical catalog names. */
    private static final Map<String, String> PRODUCT_ALIASES = new LinkedHashMap<>();
    /** Maps unit aliases to canonical base units. */
    private static final Map<String, String> UNIT_ALIASES = new HashMap<>();
    /** Bulk-container words → multiplier + base unit hint (e.g. a "peti" of oil ≈ 15 L). */
    private static final Map<String, double[]> CONTAINER_UNITS = new HashMap<>();

    static {
        // Product aliases
        alias("Sugar", "sugar", "cheeni", "chini", "shakkar");
        alias("Cooking Oil", "oil", "cooking oil", "tel", "tail", "refined", "refined oil");
        alias("Biscuits", "biscuit", "biscuits", "biskut", "parle");
        alias("Rice", "rice", "chawal", "chaawal", "basmati");
        alias("Wheat Flour", "atta", "aata", "flour", "wheat", "wheat flour");
        alias("Tea", "tea", "chai", "chaai", "chaipatti");
        alias("Salt", "salt", "namak");
        alias("Pulses", "dal", "daal", "pulses", "toor", "arhar", "moong");
        alias("Detergent", "detergent", "surf", "washing powder", "sabun");
        alias("Milk Powder", "milk powder", "doodh", "milk");

        // Units
        for (String s : new String[]{"kg", "kilo", "kilos", "kilogram", "kilogram", "kilogrammes", "kgs"}) UNIT_ALIASES.put(s, "KG");
        for (String s : new String[]{"l", "ltr", "litre", "litres", "liter", "liters"}) UNIT_ALIASES.put(s, "L");
        for (String s : new String[]{"packet", "packets", "pkt", "pack", "packs"}) UNIT_ALIASES.put(s, "PACKET");
        for (String s : new String[]{"unit", "units", "piece", "pieces", "pcs", "nos"}) UNIT_ALIASES.put(s, "UNIT");

        // Bulk containers: multiplier, then a hint (0=weight/kg-ish, treated as base units of the product)
        CONTAINER_UNITS.put("peti", new double[]{15});    // a case
        CONTAINER_UNITS.put("carton", new double[]{15});
        CONTAINER_UNITS.put("bori", new double[]{50});    // a sack (e.g. rice/sugar)
        CONTAINER_UNITS.put("sack", new double[]{50});
        CONTAINER_UNITS.put("bag", new double[]{25});
    }

    private static void alias(String canonical, String... aliases) {
        for (String a : aliases) PRODUCT_ALIASES.put(a, canonical);
    }

    private final ProductRepository productRepository;

    public NlpOrderParser(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Splits a transcript on connectors ("and", "aur", ",", "+") and parses each fragment into a
     * quantity + unit + product line. Unrecognised fragments are returned with recognized=false so
     * the frontend can prompt the shop to correct them before confirming.
     */
    public List<ParsedLine> parse(String transcript) {
        List<ParsedLine> lines = new ArrayList<>();
        if (transcript == null || transcript.isBlank()) return lines;

        String normalized = transcript.toLowerCase(Locale.ROOT)
                .replace("&", " and ")
                .replace("+", " and ");
        String[] fragments = normalized.split("\\b(and|aur|tatha|,|;|\\bplus\\b)\\b");

        for (String fragment : fragments) {
            String frag = fragment.trim();
            if (frag.isEmpty()) continue;
            ParsedLine line = parseFragment(frag);
            if (line != null) lines.add(line);
        }
        return lines;
    }

    private ParsedLine parseFragment(String frag) {
        // Extract the first number in the fragment.
        Matcher num = Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(frag);
        double qty = 0;
        if (num.find()) {
            qty = Double.parseDouble(num.group(1));
        }

        // Detect a bulk container word (peti/bori...) which multiplies quantity.
        double containerMultiplier = 1;
        for (var e : CONTAINER_UNITS.entrySet()) {
            if (frag.contains(e.getKey())) {
                containerMultiplier = e.getValue()[0];
                break;
            }
        }

        // Detect the unit.
        String unit = null;
        for (var e : UNIT_ALIASES.entrySet()) {
            if (containsWord(frag, e.getKey())) {
                unit = e.getValue();
                break;
            }
        }

        // Detect the product by alias.
        String canonical = null;
        for (var e : PRODUCT_ALIASES.entrySet()) {
            if (frag.contains(e.getKey())) {
                canonical = e.getValue();
                break;
            }
        }

        if (canonical == null && qty == 0) {
            return null; // nothing usable in this fragment
        }

        double finalQty = qty * containerMultiplier;

        // Resolve against the actual catalog for the matched name + canonical unit.
        Product matched = canonical == null ? null :
                productRepository.findByNameIgnoreCase(canonical).orElse(null);
        String resolvedUnit = matched != null ? matched.getBaseUnit() : (unit != null ? unit : "UNIT");
        boolean recognized = matched != null && finalQty > 0;

        return new ParsedLine(
                canonical != null ? canonical : frag,
                matched != null ? matched.getName() : null,
                finalQty,
                resolvedUnit,
                recognized);
    }

    private boolean containsWord(String haystack, String word) {
        return Pattern.compile("\\b" + Pattern.quote(word) + "\\b").matcher(haystack).find();
    }
}
