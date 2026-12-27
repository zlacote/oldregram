// Copyright (c) 2012, Rick Maddy
// All rights reserved.
//
// Redistribution and use in source and binary forms, with or without
// modification, are permitted provided that the following conditions are met:
//
// * Redistributions of source code must retain the above copyright notice, this
//   list of conditions and the following disclaimer.
//
// * Redistributions in binary form must reproduce the above copyright notice,
//   this list of conditions and the following disclaimer in the documentation
//   and/or other materials provided with the distribution.
//
// THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
// ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
// WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
// DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
// FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
// DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS
// OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
// CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
// OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
// OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.

package org.telegram.PhoneFormat;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RuleSet {
    public int matchLen;
    public ArrayList<PhoneRule> rules = new ArrayList<PhoneRule>();
    public boolean hasRuleWithIntlPrefix;
    public boolean hasRuleWithTrunkPrefix;
    public static Pattern pattern = Pattern.compile("[0-9]+");

    String format(String str, String intlPrefix, String trunkPrefix, boolean prefixRequired) {
        if (str.length() < matchLen) {
            return null;
        }
        final int val = parseValue(str);
        PhoneRule rule = findRule(val, str.length(), intlPrefix, trunkPrefix, prefixRequired, false);
        if (rule == null && !prefixRequired) {
            rule = findFallbackRule(val, str.length(), intlPrefix, trunkPrefix, false, false);
        }
        return rule != null ? rule.format(str, intlPrefix, trunkPrefix) : null;
    }

    boolean isValid(String str, String intlPrefix, String trunkPrefix, boolean prefixRequired) {
        if (str.length() < matchLen) {
            return false;
        }
        final int val = parseValue(str);
        PhoneRule rule = findRule(val, str.length(), intlPrefix, trunkPrefix, prefixRequired, true);
        if (rule == null && !prefixRequired) {
            rule = findFallbackRule(val, str.length(), intlPrefix, trunkPrefix, true, true);
        }
        return rule != null;
    }

    private int parseValue(String str) {
        int val = 0;
        Matcher matcher = pattern.matcher(str.substring(0, matchLen));
        if (matcher.find()) {
            val = Integer.parseInt(matcher.group(0));
        }
        return val;
    }

    private PhoneRule findRule(int val, int length, String intlPrefix, String trunkPrefix, boolean prefixRequired, boolean exactLength) {
        for (PhoneRule rule : rules) {
            if (ruleMatches(rule, val, length, exactLength) && matchesPrefixes(rule, intlPrefix, trunkPrefix, prefixRequired)) {
                return rule;
            }
        }
        return null;
    }

    private PhoneRule findFallbackRule(int val, int length, String intlPrefix, String trunkPrefix, boolean exactLength, boolean checkHasRule) {
        if (intlPrefix != null && (!checkHasRule || !hasRuleWithIntlPrefix)) {
            for (PhoneRule rule : rules) {
                if (ruleMatches(rule, val, length, exactLength) && (trunkPrefix == null || (rule.flag12 & 0x01) != 0)) {
                    return rule;
                }
            }
        } else if (trunkPrefix != null && (!checkHasRule || !hasRuleWithTrunkPrefix)) {
            for (PhoneRule rule : rules) {
                if (ruleMatches(rule, val, length, exactLength) && (intlPrefix == null || (rule.flag12 & 0x02) != 0)) {
                    return rule;
                }
            }
        }
        return null;
    }

    private static boolean ruleMatches(PhoneRule rule, int val, int length, boolean exactLength) {
        if (val < rule.minVal || val > rule.maxVal) {
            return false;
        }
        return exactLength ? length == rule.maxLen : length <= rule.maxLen;
    }

    private static boolean matchesPrefixes(PhoneRule rule, String intlPrefix, String trunkPrefix, boolean prefixRequired) {
        if (prefixRequired) {
            return ((rule.flag12 & 0x03) == 0 && trunkPrefix == null && intlPrefix == null)
                    || (trunkPrefix != null && (rule.flag12 & 0x01) != 0)
                    || (intlPrefix != null && (rule.flag12 & 0x02) != 0);
        }
        return (trunkPrefix == null && intlPrefix == null)
                || (trunkPrefix != null && (rule.flag12 & 0x01) != 0)
                || (intlPrefix != null && (rule.flag12 & 0x02) != 0);
    }
}
