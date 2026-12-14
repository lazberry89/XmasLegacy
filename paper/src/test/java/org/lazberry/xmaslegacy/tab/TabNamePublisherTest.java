package org.lazberry.xmaslegacy.tab;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import org.junit.jupiter.api.Test;
import org.lazberry.xmaslegacy.prefix.ServerPrefix;
import org.lazberry.xmaslegacy.roles.ServerRoles;
import org.lazberry.xmaslegacy.user.User;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TabNamePublisherTest {
	@Test
	void aliasDoesNotInheritPrefixStyle() {
		User user = new User(UUID.randomUUID(), ServerRoles.USER, "tester");
		user.setAlias("별칭");
		user.setEquipPrefix(new ServerPrefix() {
			@Override public Component prefix() {return Component.text("[칭호]", NamedTextColor.RED);}
			@Override public int ordinal() {return 0;}
			@Override public String name() {return "TEST";}
		});

		Component tab = TabNamePublisher.tabName(user);

		assertEquals(Style.empty(), tab.style()); // the root's style is what the alias would inherit
		assertEquals(Component.text("별칭"), tab.children().getLast());
	}
}
