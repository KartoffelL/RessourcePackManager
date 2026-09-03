package Kartoffel.Licht.minecraft.ressourcepackmanager;

public class NBTString2JsonFormatter {

    public static void main(String[] args) {
        System.out.println(format("[test={coolv:1b,test:false}]"));
    }

    public static String format(String nbt) {
        char[] cs = nbt.toCharArray();
//		int depth = 0;
        boolean escaped = false;
        boolean string = false;
        boolean pretentString = false;
        boolean value = false;
//		boolean valueStartsDigit = false;
//		System.out.println();
        StringBuilder result = new StringBuilder(nbt.length());
        StringBuilder valueResult = null;
        int i = 0;
        for (; i < cs.length; i++) {
            if (escaped) {
                escaped = false;
                result.append(cs[i]);
                continue; //Ignore Escaped characters
            }
            if (cs[i] == '\\') {
                escaped = true;
                result.append(cs[i]);
            } else {
                if (cs[i] == '"') {
                    string = !string;
                    result.append(cs[i]);
                } else if (!string) {
                    if (Character.isAlphabetic(cs[i]) || Character.isDigit(cs[i]) || cs[i] == '.' || cs[i] == '_' || cs[i] == '-') {
                        if (!pretentString) {
                            if (!value)
                                result.append('"');
                            else
                                valueResult = new StringBuilder();
                            pretentString = true;
                        }
                        if (valueResult == null) //Remove minecraft nbt '1b' or '3s'
                            result.append(cs[i]);
                        else
                            valueResult.append(cs[i]);
                    } else {
                        if (pretentString) {
                            if (!value)
                                result.append('"');
                            else {
                                result.append(filterValue(valueResult));
                                valueResult = null;
                            }
                            pretentString = false;
                        }
                        value = false;
                        if (cs[i] == '[' || cs[i] == '{' || cs[i] == '(') {
//							depth++;
                            result.append(cs[i]);
                        } else if (cs[i] == ']' || cs[i] == '}' || cs[i] == ')') {
//							depth--;
                            result.append(cs[i]);
                        } else if (cs[i] == '=') {
                            result.append(':');
                            value = true;
                        } else if (cs[i] == ':') {
                            result.append(':');
                            value = true;
                        } else
                            result.append(cs[i]);
                    }
                } else {
                    result.append(cs[i]);
                }
            }
        }
        result.setCharAt(0, '{');
        result.setCharAt(result.length() - 1, '}');
        return result.toString();
    }

    public static StringBuilder filterValue(StringBuilder builder) {
        char last = builder.charAt(builder.length() - 1);
        if (builder.length() == 2 && last == 'b')
            return new StringBuilder(builder.charAt(0) == '0' ? "false" : "true");
        return builder;
    }

}
