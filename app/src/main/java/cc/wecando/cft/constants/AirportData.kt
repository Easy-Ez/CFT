
package cc.wecando.cft.constants

data class AirportInfo(val code: String, val name: String, val country: String, val region: String)

val AllAirports: List<AirportInfo> = listOf(
    // 亚太地区
    AirportInfo("HKG", "香港", "中国香港", "亚太"),
    AirportInfo("TPE", "台北", "中国台湾", "亚太"),
    AirportInfo("NRT", "东京成田", "日本", "亚太"),
    AirportInfo("KIX", "大阪", "日本", "亚太"),
    AirportInfo("FUK", "福冈", "日本", "亚太"),
    AirportInfo("ICN", "首尔仁川", "韩国", "亚太"),
    AirportInfo("SIN", "新加坡", "新加坡", "亚太"),
    AirportInfo("BKK", "曼谷", "泰国", "亚太"),
    AirportInfo("HAN", "河内", "越南", "亚太"),
    AirportInfo("SGN", "胡志明市", "越南", "亚太"),
    AirportInfo("MNL", "马尼拉", "菲律宾", "亚太"),
    AirportInfo("CGK", "雅加达", "印度尼西亚", "亚太"),
    AirportInfo("KUL", "吉隆坡", "马来西亚", "亚太"),
    AirportInfo("BOM", "孟买", "印度", "亚太"),
    AirportInfo("DEL", "新德里", "印度", "亚太"),
    AirportInfo("MAA", "金奈", "印度", "亚太"),
    AirportInfo("SYD", "悉尼", "澳大利亚", "亚太"),
    AirportInfo("MEL", "墨尔本", "澳大利亚", "亚太"),
    AirportInfo("AKL", "奥克兰", "新西兰", "亚太"),

    // 北美地区
    AirportInfo("LAX", "洛杉矶", "美国", "北美"),
    AirportInfo("SJC", "圣何塞", "美国", "北美"),
    AirportInfo("SEA", "西雅图", "美国", "北美"),
    AirportInfo("SFO", "旧金山", "美国", "北美"),
    AirportInfo("PDX", "波特兰", "美国", "北美"),
    AirportInfo("DEN", "丹佛", "美国", "北美"),
    AirportInfo("ORD", "芝加哥", "美国", "北美"),
    AirportInfo("DFW", "达拉斯", "美国", "北美"),
    AirportInfo("IAH", "休斯顿", "美国", "北美"),
    AirportInfo("EWR", "纽瓦克", "美国", "北美"),
    AirportInfo("IAD", "华盛顿", "美国", "北美"),
    AirportInfo("BOS", "波士顿", "美国", "北美"),
    AirportInfo("ATL", "亚特兰大", "美国", "北美"),
    AirportInfo("MIA", "迈阿密", "美国", "北美"),
    AirportInfo("YYZ", "多伦多", "加拿大", "北美"),
    AirportInfo("YVR", "温哥华", "加拿大", "北美"),
    AirportInfo("YUL", "蒙特利尔", "加拿大", "北美"),

    // 欧洲地区
    AirportInfo("LHR", "伦敦", "英国", "欧洲"),
    AirportInfo("CDG", "巴黎", "法国", "欧洲"),
    AirportInfo("FRA", "法兰克福", "德国", "欧洲"),
    AirportInfo("AMS", "阿姆斯特丹", "荷兰", "欧洲"),
    AirportInfo("ZRH", "苏黎世", "瑞士", "欧洲"),
    AirportInfo("MAD", "马德里", "西班牙", "欧洲"),
    AirportInfo("MXP", "米兰", "意大利", "欧洲"),
    AirportInfo("ARN", "斯德哥尔摩", "瑞典", "欧洲"),
    AirportInfo("CPH", "哥本哈根", "丹麦", "欧洲"),
    AirportInfo("OSL", "奥斯陆", "挪威", "欧洲"),
    AirportInfo("WAW", "华沙", "波兰", "欧洲"),

    // 其他地区
    AirportInfo("GRU", "圣保罗", "巴西", "南美"),
    AirportInfo("JNB", "约翰内斯堡", "南非", "非洲"),
    AirportInfo("DXB", "迪拜", "阿联酋", "中东")
)
