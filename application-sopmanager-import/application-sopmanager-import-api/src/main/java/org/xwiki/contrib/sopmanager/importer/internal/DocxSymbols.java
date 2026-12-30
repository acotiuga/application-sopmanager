/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.xwiki.contrib.sopmanager.importer.internal;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Converts the characters of the symbol fonts of Word (Wingdings, Wingdings 2, Symbol) to Unicode characters: the
 * check boxes of the checklists ("☐ Ja ☐ Nein"), the check marks, the arrows, the bullets and the Greek letters. Word
 * stores these characters either as symbols ({@code <w:sym w:font="Wingdings" w:char="F06F"/>}, as inserted with
 * "Insert Symbol", and as the office server writes them when it converts a Word 97-2003 document) or as text in a run
 * formatted with the symbol font; their codes are the positions in the font, not Unicode characters.
 *
 * @version $Id$
 * @since 1.1
 */
public final class DocxSymbols
{
    /**
     * The character replacing the characters of the symbol fonts that have no Unicode equivalent here, as for the
     * PDF documents.
     */
    static final String UNKNOWN = PdfInlineConverter.BULLET;

    /**
     * An empty check box.
     */
    static final String BOX = "☐";

    /**
     * A checked box, as Word displays a checked check box form field.
     */
    static final String CHECKED_BOX = "☒";

    /**
     * The start of the private use area where Word maps the characters of the symbol fonts: U+F020 is the character
     * 0x20 of the font.
     */
    private static final int SYMBOL_FONT_AREA = 0xF000;

    private static final int FONT_POSITIONS = 0x100;

    private static final int HEX = 16;

    /**
     * The characters of Wingdings with a Unicode equivalent: each the position in the font, in two hexadecimal
     * digits, then the character. The boxes (0x6F to 0x72, 0xA8) are the check boxes of the checklists.
     */
    private static final String WINGDINGS = "6C●6E■6F☐70☐71☐72☐76❖9F•A7▪A8☐D8➢E0➔E8➔F0⇨FB✘FC✔FD☒FE☑";

    private static final String WINGDINGS_2 = "4F✘50✔52☑53☒54☒A3☐";

    /**
     * The characters of Symbol that differ from ASCII, under 0x40, and its signs over 0x7F; its letters are in
     * {@link #SYMBOL_LETTERS}.
     */
    private static final String SYMBOL = "22∀24∃27∋2D−A3≤AC←AE→B0°B1±B3≥B4×B7•B9≠BB≈DE⇒";

    /**
     * The Greek letters of the Symbol font, from A (0x41) to z (0x7A); a space for the positions between the upper
     * and the lower case letters, which are not letters.
     */
    private static final String SYMBOL_LETTERS = "ΑΒΧΔΕΦΓΗΙϑΚΛΜΝΟΠΘΡΣΤΥςΩΞΨΖ      αβχδεφγηιϕκλμνοπθρστυϖωξψζ";

    private static final int FIRST_SYMBOL_LETTER = 0x41;

    private static final Map<String, Map<Integer, String>> FONTS = Map.of("wingdings", table(WINGDINGS),
        "wingdings 2", table(WINGDINGS_2), "symbol", symbolTable());

    private DocxSymbols()
    {
    }

    /**
     * @param font the name of a font
     * @return whether it is a symbol font whose characters are converted
     */
    public static boolean isSymbolFont(String font)
    {
        return font != null && FONTS.containsKey(font.trim().toLowerCase(Locale.ROOT));
    }

    /**
     * @param font the font of a symbol, as {@code w:font} of {@code <w:sym>}
     * @param code the code of the symbol, in hexadecimal, as {@code w:char} of {@code <w:sym>} (e.g. "F06F")
     * @return the Unicode text of the symbol; {@link #UNKNOWN} for a symbol of a symbol font with no equivalent; an
     *     empty text if the code is not valid
     */
    public static String symbol(String font, String code)
    {
        int character;
        try {
            character = Integer.parseInt(code.trim(), 16);
        } catch (NumberFormatException e) {
            return "";
        }
        if (character < 0 || character > Character.MAX_CODE_POINT) {
            return "";
        }
        if (!isSymbolFont(font)) {
            // A symbol of a font that has Unicode characters.
            return character >= SYMBOL_FONT_AREA && character < SYMBOL_FONT_AREA + FONT_POSITIONS
                ? String.valueOf((char) (character - SYMBOL_FONT_AREA)) : new String(Character.toChars(character));
        }
        return convert(font, character);
    }

    /**
     * @param font a symbol font, see {@link #isSymbolFont(String)}
     * @param text a text formatted with the symbol font
     * @return the text, its characters converted to Unicode characters; the spaces kept
     */
    public static String text(String font, String text)
    {
        StringBuilder converted = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            converted.append(Character.isWhitespace(character) ? String.valueOf(character) : convert(font, character));
        }
        return converted.toString();
    }

    private static String convert(String font, int character)
    {
        int position = character >= SYMBOL_FONT_AREA ? character - SYMBOL_FONT_AREA : character;
        if (position == ' ') {
            return " ";
        }
        return FONTS.get(font.trim().toLowerCase(Locale.ROOT)).getOrDefault(position, UNKNOWN);
    }

    private static Map<Integer, String> table(String characters)
    {
        Map<Integer, String> table = new HashMap<>();
        for (int i = 0; i + 2 < characters.length(); i += 3) {
            table.put(Integer.parseInt(characters.substring(i, i + 2), HEX), characters.substring(i + 2, i + 3));
        }
        return table;
    }

    private static Map<Integer, String> symbolTable()
    {
        Map<Integer, String> table = new HashMap<>();
        // The digits and the punctuation are the same as in ASCII, except a few signs.
        for (int position = ' '; position < '@'; position++) {
            table.put(position, String.valueOf((char) position));
        }
        for (int i = 0; i < SYMBOL_LETTERS.length(); i++) {
            char letter = SYMBOL_LETTERS.charAt(i);
            if (letter != ' ') {
                table.put(FIRST_SYMBOL_LETTER + i, String.valueOf(letter));
            }
        }
        table.putAll(table(SYMBOL));
        return table;
    }
}
