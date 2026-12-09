package com.jwebmp.plugins.fontawesome5pro;

import com.jwebmp.core.base.angular.client.annotations.references.NgImportModule;
import com.jwebmp.core.base.angular.client.annotations.references.NgImportReference;
import com.jwebmp.plugins.fontawesome5.FontAwesome;

/**
 * A Font Awesome Pro duotone icon: the {@code fa-duotone-icon} Angular component of {@code @fortawesome/angular-fontawesome},
 * which renders the two layers of a duotone icon (colours via primary and secondary colour). Needs the Pro duotone
 * package or a Kit.
 *
 * @param <J>
 * 		Always this type
 */
@NgImportReference(value = "FaDuotoneIconComponent", reference = "@fortawesome/angular-fontawesome")
@NgImportModule("FaDuotoneIconComponent")
public class FontAwesomeDuotone<J extends FontAwesomeDuotone<J>> extends FontAwesome<J> {
    /**
     * Creates a duotone icon, rendered with the {@code fa-duotone-icon} component.
     */
    public FontAwesomeDuotone() {
        setTag("fa-duotone-icon");
    }
}
