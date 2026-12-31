package com.nisovin.shopkeepers.templates;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

/**
 * Tests trade template parsing and currency keyword resolution.
 */
public class TradeTemplateParserTest {

	@Test
	public void parsesCurrencyKeywordAndItemData() throws TradeTemplateException {
		String yaml = """
				trades:
				  - result:
				      item: minecraft:bread
				      amount: 3
				    item1: currency
				    item1-amount: 2
				  - result:
				      id: minecraft:enchanted_book
				      count: 1
				      components:
				        minecraft:stored_enchantments:
				          minecraft:unbreaking: 3
				    item1:
				      item: currency
				      amount: 12
				    item2:
				      item: minecraft:book
				      amount: 1
				""";

		TradeTemplate template = TradeTemplateParser.parseYaml("example", yaml);

		assertEquals("example", template.getName());
		assertEquals(2, template.getTrades().size());

		TradeTemplateEntry first = template.getTrades().get(0);
		assertFalse(first.getResult().isCurrency());
		assertEquals("minecraft:bread", first.getResult().getItemData());
		assertEquals(3, first.getResult().getAmount());
		assertTrue(first.getItem1().isCurrency());
		assertEquals(CurrencyKeyword.BASE, first.getItem1().getCurrencyKeyword());
		assertEquals(2, first.getItem1().getAmount());
		assertNull(first.getItem2());

		TradeTemplateEntry second = template.getTrades().get(1);
		assertTrue(second.getResult().getItemData() instanceof Map);
		assertEquals(1, second.getResult().getAmount());
		assertTrue(second.getItem1().isCurrency());
		assertEquals(12, second.getItem1().getAmount());
		assertEquals("minecraft:book", second.getItem2().getItemData());
		assertEquals(1, second.getItem2().getAmount());
	}

	@Test
	public void parsesHighCurrencyKeyword() throws TradeTemplateException {
		Map<String, Object> trade = new LinkedHashMap<>();
		trade.put("result", "minecraft:diamond");
		trade.put("item1", "high-currency");
		trade.put("item1-amount", 4);
		Map<String, Object> root = new LinkedHashMap<>();
		root.put("trades", List.of(trade));

		TradeTemplate template = TradeTemplateParser.parse("high", root);
		TemplateItemSpec item1 = template.getTrades().get(0).getItem1();
		assertTrue(item1.isCurrency());
		assertEquals(CurrencyKeyword.HIGH, item1.getCurrencyKeyword());
		assertEquals(4, item1.getAmount());
	}

	@Test
	public void rejectsInvalidAmount() {
		String yaml = """
				trades:
				  - result: minecraft:bread
				    item1: currency
				    item1-amount: 0
				""";
		try {
			TradeTemplateParser.parseYaml("bad-amount", yaml);
			fail("Expected TradeTemplateException");
		} catch (TradeTemplateException e) {
			assertTrue(e.getMessage().contains("amount must be between"));
		}
	}

	@Test
	public void rejectsMissingItem1() {
		String yaml = """
				trades:
				  - result: minecraft:bread
				""";
		try {
			TradeTemplateParser.parseYaml("missing-item", yaml);
			fail("Expected TradeTemplateException");
		} catch (TradeTemplateException e) {
			assertTrue(e.getMessage().contains("missing 'item1'"));
		}
	}

	@Test
	public void resolvesCurrencyKeywordToConfiguredItem() throws TradeTemplateException {
		TemplateItemSpec spec = TemplateItemSpec.currency(CurrencyKeyword.BASE, 5);
		Map<String, Object> coin = new LinkedHashMap<>();
		coin.put("id", "minecraft:gold_nugget");
		coin.put("components", Map.of(
				"minecraft:custom_data",
				"{PublicBukkitValues:{\"coinoftherealm:coin\":1b}}"
		));

		ResolvedTemplateItem resolved = TradeTemplateResolver.resolveItem(spec, keyword -> {
			if (keyword == CurrencyKeyword.BASE) {
				return coin;
			}
			return null;
		});

		assertEquals(5, resolved.getAmount());
		assertTrue(resolved.getItemData() instanceof Map);
		@SuppressWarnings("unchecked")
		Map<String, Object> resolvedData = (Map<String, Object>) resolved.getItemData();
		assertEquals("minecraft:gold_nugget", resolvedData.get("id"));
		assertEquals(5, resolvedData.get("count"));
		assertTrue(resolvedData.containsKey("components"));
	}

	@Test
	public void resolvesCompactCurrencyItemAndAppliesAmount() throws TradeTemplateException {
		TemplateItemSpec spec = TemplateItemSpec.currency(CurrencyKeyword.BASE, 8);
		ResolvedTemplateItem resolved = TradeTemplateResolver.resolveItem(
				spec,
				keyword -> "minecraft:emerald"
		);

		assertEquals(8, resolved.getAmount());
		@SuppressWarnings("unchecked")
		Map<String, Object> resolvedData = (Map<String, Object>) resolved.getItemData();
		assertEquals("minecraft:emerald", resolvedData.get("id"));
		assertEquals(8, resolvedData.get("count"));
	}

	@Test
	public void failsWhenHighCurrencyIsMissing() {
		TemplateItemSpec spec = TemplateItemSpec.currency(CurrencyKeyword.HIGH, 1);
		try {
			TradeTemplateResolver.resolveItem(spec, keyword -> null);
			fail("Expected TradeTemplateException");
		} catch (TradeTemplateException e) {
			assertTrue(e.getMessage().contains("high-currency"));
		}
	}
}
