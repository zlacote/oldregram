package org.telegram.ui.Components;

import java.util.HashMap;
import java.util.List;

/**
 * Shared phone number mask hint resolver used by login and contact creation screens.
 */
public final class CountryHintHelper {

    private CountryHintHelper() {
    }

    public static int updateHint(AnimatedPhoneNumberEditText phoneField, String code, HashMap<String, List<String>> phoneFormatMap, int wasCountryHintIndex) {
        String str = phoneField.getText() != null ? phoneField.getText().toString().replace(" ", "") : "";
        List<String> patterns = phoneFormatMap.get(code);
        if (patterns != null && !patterns.isEmpty()) {
            int index = -1;
            if (!str.isEmpty()) {
                for (int i = 0; i < patterns.size(); i++) {
                    String pattern = patterns.get(i);
                    if (str.startsWith(pattern.replace(" ", "").replace("X", "").replace("0", ""))) {
                        index = i;
                        break;
                    }
                }
            }
            if (index == -1) {
                for (int i = 0; i < patterns.size(); i++) {
                    String pattern = patterns.get(i);
                    if (pattern.startsWith("X") || pattern.startsWith("0")) {
                        index = i;
                        break;
                    }
                }
                if (index == -1) {
                    index = 0;
                }
            }
            if (wasCountryHintIndex != index) {
                String hint = patterns.get(index);
                int ss = phoneField.getSelectionStart(), se = phoneField.getSelectionEnd();
                phoneField.setHintText(hint != null ? hint.replace('X', '0') : null);
                phoneField.setSelection(
                    Math.max(0, Math.min(phoneField.length(), ss)),
                    Math.max(0, Math.min(phoneField.length(), se))
                );
                return index;
            }
        } else if (wasCountryHintIndex != -1) {
            int ss = phoneField.getSelectionStart(), se = phoneField.getSelectionEnd();
            phoneField.setHintText(null);
            phoneField.setSelection(
                Math.max(0, Math.min(phoneField.length(), ss)),
                Math.max(0, Math.min(phoneField.length(), se))
            );
            return -1;
        }
        return wasCountryHintIndex;
    }
}
