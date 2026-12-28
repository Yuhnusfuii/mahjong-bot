package com.mahjongbot.core.vision

/** Made by MakeFaces.kt (tests) from the video: faces that can't be learned while playing. */
object Flowers {
    /** Flowers match each other although they look different. The other two were never seen. */
    val all: List<Face> by lazy { listOf(Face.decode(MUM), Face.decode(BAMBOO)) }

    private const val MUM =
        "oegqijsmnwstzxyAABBCCBCDADDADDADDADDADDADDADDADDADDADDADDADDADDADDADDzDDzDDzDDzCDzCDyCDyCDxBCvzBsxypsunqrlno" +
        "rjktmnupqyuvAyzBBBBCDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDADDADDADDADDADDADDADDzDDzCDyCDwABuyzruwqtuors" +
        "tmnupqwrszwxAzABBCCCDCDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDADDADDADDzCDxBCvzAtwxruwqtu" +
        "xttyvwzxxBAACCCCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDBDDBDDBDDACDzBCxzBwzAvxz" +
        "zyyAzzAAACCCCDDDDDDDDDDDDEDDEDDEDDEDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDECDDCDDCDDBDDACDzBCyBCxAC" +
        "BABBBBBCCCDDDDDDDDDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDDEEDEEDEEDEEDEEDDDCDDBDDzCDyBCxBC" +
        "BCCBCCCCDCDDDDDDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDEEDEEDEEDEEDEDDEEDEEDEEDEDDEDDEDDEEDDEDDEEDEDDEDCDDBDDACDzBDyBC" +
        "BCCBCDCDDCDDDDDDDEDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDEEDEEDEEDEDDEDDEDDEDDEDDEDDEDDEDDDDDDEEDEEDEDDDDBDDACDzBDyBC" +
        "BCDBCDCDDCDDDDDDDDDEDDEDDEDDEDDEDDEDDEDDEDDEDEEDEDDEDDEDDEDDEDDEDDEDDEDDEDDEDDDDDDDDDEDDEDDEDDDDCDDACDzBCyBC" +
        "BCDBCDCDDCDDDDDDDDDDDDEDDEDDEDDEDDEDDEDDEDEEDEEDEDDEDDEDDDDDDDDDDDDDDDDDEDDDDDDDDDEDDEDDEDDEDDDDCDDACDzBCyBC" +
        "ACDBCDCDDCDDDDDDDDDDDDDDDEDDEDEEDEEDEEDEEDEEDEEDEDDEDDDDDDDDDDDDDDDDDDDDDDDDDDDEDDEDDEDDEDDEDDDDCDDACDzBCxBC" +
        "ACDBCDBCDCDDDDDDDDDDDDDDDEDDEDDEDEEDEDDEDDEDDEDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDEDDEDDEDDEDDEDDDDCDDACDzBCxBC" +
        "ACDBCDBCDCDDDDDDDDDDDDDDDEDDEDDEDEEDEDDEDDEDDEDDEDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDEDDEDDEDDDDCDDzCDzBCxBC" +
        "ABDBCDBCDCDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDCDDCDCBDCBDCBDCBDCBDDCDDCDDDDDDDDDDDDEDDEDDDEDDDDDDDBDDzCDyBCxBC" +
        "ABCACDBCDCDDDDDDDDEDDDDDDDDDDDDDDDDCDCBDCACBzDAyDAxCAxCAwDAxCAxCByDByDCADCBDDCDDCDDDDDDDDDDDDDDDBDDzCDyBCxAC" +
        "zBCACDBCDCDDDDDDDDEDDDDDDDDDDDDCCDBACByCAxCyuCytCysCysCxrCyrCysCytCytDAwDBxDBzDCBDDCDDDDDDDDDDDDBDDzCCyBCxAC" +
        "zBCACDBCDCDDDDDDDDEDDDDDDDCDCCCBACAxCyuCysBwpCvoCvnCvnCumCvmCwnCwoCwoCyrCztDzvDByDCADCCDDDDDDCDDBCDzBDyBCxAC" +
        "zBCABCBCDCDDDDDDDDDDDDDCDCACBzCzwBxsCwpCvnBtkCsiCtiCtiCsgCthCuiBtiBtiCvlCwnCxqDytDAxDBzDCBCDCCDDBCDzBDyBCwAC" +
        "zBCABCACDCDDDDDDDDDCCCCACAxCzuBwrBunBtkCtiBrfCreCreCreCqcCrdCseCseBreCuhCuiCulCwoCysCzwCBzCCBCDCBCDzBDyBCwAC" +
        "yBCABCACDCDDDDDDDCDCACAyBytBwqBumBsiCrgCsfCqcCqcDrcCrcCqbDrcDsdCrcCrcDteCtfCtgCujCwoCxsCzwCBzBCCACDyBCyBCwAC" +
        "yBCABCACDCDDDDCDCBCByBzvBwqBulBshBqfCqdDrdCqbDqbDrbDrbCqaDrbDscCrbCrbDtdCsdCrdCsgCtjBvnBxsBAxBBAABCyBCyBCwAC" +
        "yBCzBCACDBDDCDCCCACAwBxrBumBshBreCqcCqbDrbCqbDqaDrbCraCqaDqaDrbCrbDrbDscCscCrcCrdBrgBtjBvoBytBAyABAzBCyBCwAC" +
        "yBCzBCACCBCCCCBCAyBytBvoBtjBrfBqcCpbCqbDrbCqaCqaCraCq9Cp9Cq9CqaCqaDraDsbCrbCrbCqcCreBsgBulBxqBzvAAyyAByBCwAC" +
        "yBCzBCACCBBBBAyBzvBwpAtkAqgBpdBpbBoaCpaCqaCq9Cp8Cp8Cp8Bo8Cp8Cp8Cp9Cq9CraCrbCqbCqcCqdBreBsiBvmBxsAzwyAzyABwAC" +
        "yBCzBCABCBBABAxBxsBunArhAodAobBnaBo9Cp9Cp9Cp8Co8Bo7Bo7Bn7Bo7Bo8Bo8Cp9Cq9CqaCqaCpbBpbBqcBrfBtkBwpByuzzyyAAwAB" +
        "yACzBCzBCBBABAxCxsBunBqhAodAnaBnaBn9Bo9Cp9Co8Bo7Bn7Bn7Bm7Bm7Bn7Bn7Cn8Co8Cp9CpaCpaBpbBqcBrfCtkCwpByuzzyyAAwAB" +
        "yACzBCzBCBBABAxBxsBunAqhAncAmaAm9Am8Am8Bn8Bm7Am6Al6Al6Al6Al6Bl6Bm7Bm7Bm7Bn8Bn9BoaBpbBqcBrfCtkCwpByuyzyyAAwAB" +
        "yACzBCzBCBBBCAyCytBvoBriAodzmazl9zl8zl7Al7Al7zk6zj6zj5zj6Ak6Bl7Bl7Bl7Bl7Al8Am8Bn9BoaBqcCsgCulCxqBzvzAzyABwAC" +
        "xACzBCzCCBCCCCACAwCxrBtlAqfAnbzmazl9zl8Al8zk7zj7zj6zj6zj6Ak7Bl8Bm8Bm8Bm8Al8Am8Bn9BobCqdCtiCwnCytBAxzAAyACwAC" +
        "xACzBCzBCBCDCCCDBzCzuCwpBsjBpeAnbAmazl9zl8zk7zj7yi7yi7zj7Ak8Bl8Bm8Bm9Bm9Am9Am9BoaCqdCsgDvlDyqCAvBBzyBBxBCwAC" +
        "xACzBCzBCBCDCDCDCADAwCxrCumBshApdAnbAm9zl8zk8yj8yj8yj8zk9Al9BmaBmaBnaBnaAnaAnaBpcCsfCujCxoCztCBxBBAyBCxBCwAC" +
        "xACzBCzBCBCDCDDDDBDBzDzuCxqCvlBshBqeBpcAnbAmbAmbzlbAmbAncBodBocBocBpdBpdBpdBqeCsgDujDwnDyrCAwCCzBCByBCyBCwAC" +
        "xACzBCABCBCDDDDDDDDCBDByDzuDxqCwnCukCtiBrhBrhBqgBqgBqgBrhBrhCrhBrhCsiCtiCtiCujDwlDxoDzsCAwCCzCCCACCyBCxBCwAC" +
        "xACzBCABCBCDDDDDDDDDCDCADByDAvDzsDxpDwnCvnCvnBumBumCumCvnCvnCvnCvnCvoCwnCwnCxoDyrDztCAwCBzCCCBDDACDyBCyBCwAC" +
        "xACyBCzBCBCDCDDDDDDDDDDCDCADCyDBxDAvDztCysCytCysCxsCysCytCytCytCytCytCytCztCzuDAwCByCCzCCBCDDBDDACDyBDyBCwAC" +
        "xAByACzBCBCDCDDDDDDDDDDDDDCDDBDDADCzDByDByDByCByCBxCByCByCByCByCByCBzCByCByCCzCCACCBCCCBDDBDDBDDACDyBDyBCwAC" +
        "xzByACzBCBCDCDDDDDDDDDDDDDDDDDDDDDDCDDCDDCDDCCDCCCBCCBCCCCCCCCCBCCBCCCCCCCCCDCCDDBDDBDDBDDBDDBDDACDyBDyBCwAC" +
        "wzByACzBCBCDCDDDDDDDDDDDDDDDDDDDDDDDDDDCDDCDDCDDCDDCDDCDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDACDyBDyBCwAC" +
        "wzByACzACACCCCDCDDDDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDACDyBDxBCwAC" +
        "wzBxAByACABCBCDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDACDyBDxBCwAC" +
        "vyAwzByABzBCBCDCCDCCDCDDCDDCDDCDDCDDCDDCDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDACDyBDxBCwAC" +
        "uxzwyAxzBzBCACDBCDBCDBCDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDBDDACDzCDxBCwACvAC" +
        "tvyuwzvxzxACzBCACCACCACDBCDBCDBCDBCDBCDBCDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDzCDyBCwACvACuzC" +
        "suxtwyvxzxAByBCzBCACCACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDzCDyBCwACvACtzC" +
        "rtwsuxuwywzBxACzBCzCCACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDACDzCDzBCxBCvACuzCtzC"

    private const val BAMBOO =
        "uvwwwyxyzzABBCCCDDCDDCDDCDDCDDCDDCDECDECDECDECDECDECDDCDDCDDCDDCDDCDDBDDBDDBDDBDDBDDBDDBDDADDACDyBCwABvzAuyA" +
        "vwxxyzyzAABCBCDCDDCDDDDDDDDDDDDDEDDEDDEDDEDDEDDEDDEDDEDDDCDDCDDCDDCDDCDDCDDCDDCDDCDDCDDBDDBDDACDzCCxABwABvzA" +
        "wxyxyAyzAABCCCDCDDDDDDDDDDDDDEDDEDDEDDEDDEDDEDDEDDEDDEDDDDDDDDDCDDCDDCDCCDCCDCCDCCDCCDDCDDCDDBDDACDyBCxABwzB" +
        "yzBzABABCCCDCDDDDDDDDDDEEDEEDEEEEEEEEEEEEEDDEDDEDDEDDEDDDDDDDDDCDBBCAABzzByzBxzByACzBCBCDCCDDCDDBCDACDzBCyBC" +
        "zBCABCBCCCDDDDDDEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEEDEEDEEDEDDDDCCDBBCzzBxxAuwzsvzswztxAvzCyBDACDCDDDCDDACDACDzBC" +
        "ABCBCDBCDCDDDDEEEEEEEEDEEEEEEEEEEEEEEEEEEDEDDDDCDDCCCBBCAABzzBxxAuvzstyprxnqxmryouzrxAvACyCDBDDDCDDBCDACDzBD" +
        "ACDBCDBCDDDDDDEEEDEEDEDDEDEEDDEDEEEDEEDEDDDDCCCAAByzAwxzvvztuyrsypqxmowknvhlvhnwjqxnuzsyBxCDBEEDDDDBCDACDzCD" +
        "ACCBCDCCDDDDEDDEEDEDDEDDEDDEDDEDDEDDEEDEDDCCAAByyAvvzstyqrxopwmnvkmvhkufitdhtcjufnwkryqwBwBDBDEDDDDBDDBCDACD" +
        "ACCBCDCCDDDDEDDEEDEDDEDDEDDDDDDDDDDCDDCDDCBCzyAvvzsrxoowknvjluhjufiuehudgucftbivflwkqypvBvBDBEEDDDDBCDBCDzCD" +
        "ACCBCDCCDDDDEDDEDDEDDEDDDDDCCBABAAAAABAABzyAwvztsypowkkugiufgtdfscftcftcftbftbhvflwkqypvAvBDBEEDDDDBCDACDzCD" +
        "ACCBCDCCDDDDEDDEDDEDDEDDDDDABAyzywyxvywvywuytsyqqynnxjivehudftcdrbescetcetbetbhvflwkqyqvAwCECEEDDDDBCDACDzBD" +
        "ACCBCDCCDDDDEDDEDDEDDEDDDDDAAAwywswtqvsqvrpvqpwooxnmxjivfhvdftcdrbdsbdsbetbetchvflwkqyqvAwCDCEEDDDDBCDACDzBD" +
        "ABCBCDBCDDDDDDDEDDEDDDDDBBBxyxsvtnspkrnkrnksmlummwlmxjivegudesccrbcrbdsbdsbetchvflwkpypvAvBDBDDDDDDBCDACDzBD" +
        "zBDBCDBCDDDDDDDEDDDDCBBByzytvunrohpkenienhfpihsijujkwiivegucesbcrbcrbcsbdsbdtcguejvjnwnsysyByABBBBBABCACDzBD" +
        "zBDACDBCDCDDDDDEDDDDCABAwyxruskqmenhalealebnedpfgsgivghuegucesbcrabrbcrbcrbcsbetdhtgjuknvptyuxAyzAAzBCACDzBD" +
        "zBDACDBCDCDDDDDEDDDDCABAwywqurjpldmg8jc7jb8lcanddqegtegudfucdsbbrabqabrbbrbcrbdrcesfgrhktmqwrvywxAzzBCACDyBD" +
        "zBDACDBCDCDDDDDEEDDDCABAwywqurjqmdnh9kd7jb7lb9nccpcesdftcetbdsabqabqabqbbrbcrbcrbcqdcpegrimuorxtvzxyBBzBDyBD" +
        "yBDACDACDCDDDDDEEDDDCBBAxzxrvslrmfoiamd8lb8mcanccqcesdetcdsbcrabqabqbbrbcrbcrbbqbapb9nbcofgqkmtprwuvzzxABxAC" +
        "yBDzCDACDCDDDDDEEDEDDDDCzBzuyupvpirjdofbndbocbpcdrcesdetcdsbcrbbqbbrbcrbcrbcrbbqa8o97ma9nddohirmovssyxuzzvAB" +
        "yBDzCDACDCDDDDDEEDEEDDDDBBzwzvrxqmukgrgeqddqccqcdrcescetcdsbcrbbrbcrbcscdscdscbqa8oa6ma8mcbnfgqlmuqrxvtyyvAA" +
        "yBDzCDACDCDDDDDEEDEEDDDCBBzxzvsyqnwljtggteesddrcescetcescdsbcrbbrbcscdscescetcbra8n96l97lcanffqkluqqxvtyyvAA" +
        "yBCzCDACDCDDDDDEEEEEDEDCABywztsyonwjiuegudftcdsbescetcetcesccsccrbcscdscetcetccra9oa7mb9mdcoghrmnurqxvtyyvAA" +
        "yBCzCDACDCDDDDEEEEEEDEDCzByvztryonwiivegucetbdrbdsbescetcetcdsccrbcsbdscescetccrbbpcboedphhrlmvqqxutzyvAAwBB" +
        "yBCzCDACDCDDDDEEEEEEEEDDzByuztryonxiivdgucesbcracrbdscdscetcdsbcrbcrbcrbcsbdsbcrcdqefrhitlnvrsyvvAywBBxBCxBC" +
        "xBCzBDACDCDDDDEEEEEEEEDDzByuztryomxihvdgucesbbqabqbcrcdscescdsbbrbbqbbqbbqbbqbcrcergitknvpszvxBzyCByCCyCDyBD" +
        "xBCzBDACDCDDDDEEEEEDEEDDzByuztryomwihudfucdsbbqabqbcrbdrcdscdsbbqbaqaapaapaapacqdgthlvnrytwBzADCADDzCDzBDyBD" +
        "xBCzBDACDCDDDDEEEEEDEEDDzAyuztqynmwihudfucdsbbqabqbbrbcrbdsbcrbbqa9pa9oa9oa9oacrehujnwptzuyCABDDBDDzCDzBDyBD" +
        "xBCzBDACDCDDDDEEEEEDEDDCyAxtyspxnlvhgudfucdsbbqaapabqbbqbcrbbraapa9oa8oa8oa9oacreiujnxptzvzCBBDDBCDzCDzBDyBD" +
        "xBCzBDACDCDDDDEEEEEEDDCCyAxtysowmkugftcetbcraaqaapaaqbbqbcrbbqbapa9pa9pa9pbapbdsfjukoxptAvzDBBDDBCDzCDzBDyBD" +
        "xBCzBDACDCDDDDDEEEEEDDCCyAxtysowmjugftcetbcraaqaapaaqbbqbcrbbrbaqaaqbaqbaqbbqcftgjvloyquAwzDBBDDBCDzCDzBDyBD" +
        "xBCzBCACDBDDDDDEEDEEDDCCyAxtysowmjuhftcetbcraaqaapbbqbbqbcrbbrbaqabqbbrbcrccrcgugkwlpyquAwADCBDDBCDzCDzBDyBD" +
        "xBCzBCACDBDDCDDCDCCCCBBAwzwsxrowmkvhftcetbcraaqaaqbbqccrccrcbrbbqbbrbcrbcscdschvgkwlpyruAwADCBDDBCDzCDzBDyBD" +
        "xBCyBCzBCzBBzBAyAzxzxvywswspwomvljvgftdetbcraaqabqbcrcdscdsccscbrbcrbcrbdscdschugkwlpyruAwADCCDDBCDzCDzBDyBD" +
        "xACyBCyABxAzvyxtxvrvspvrnuolumkvjjvggudfucdsbbqbbqccrccscdsccscbrbbrbcrbcrbdscgugkwlpyquAwADCCDDBCDzCDzBDyBD" +
        "xACyBCyABxzzuywrwtouqmtojsmitkjuiivggvdfucdsbbqbbqbcrccrcdsccscbrbbqbbrbcrbdscgufkwlpxquAwADBBDDBCDzCDzBDyBD" +
        "xACyBCyABwzzuywrwtnuqltojsmitkiuiivggvdfucdsbbqbaqbbrccrccsccscbrbbrccrcdsdeseiuimwmqyrvAxADCCDDBCDzCDzBDyBD" +
        "xACyBCxABwzzvyxsxupvrnuqktnjtljujivggudfucdsbbqaaqbbqccrccsccsccrcdsefsghuhjvjmwmpyqtzuwByADCCDDBCDzCDzBDyBD" +
        "xACyBCyBByBBxAzwAyuzwsyvowrmvokvkivggudfucdsbbrbbqccrddsdeseeteftfhuijvklwmoxpqyrtzuvAxyBzADCBDDBCDzCDzBDyBD" +
        "xACyBCzBCACDBDCBCCACByBAuyvqxrnwnjvigudfucetcdsdesfftghuhivijvjkwlmwnoxqrystzuvAwwByyBzzCBBDDCDDBCDzCDzBDyBD" +
        "wABxBCyBCACDCDDDDDDDDCCCyAzuzvqyqnwljvhjvhivhiuijvklwmmwnnxooxpqyqrztuAvwByyCAzCBACBBDCBDDCDDCDDBCDzBDyBDxBC" +
        "wzBxAByBCACDBDDCDDDDDCCDzBAwAxtztqyqoxnnxmnxmnxnoxpqyrrzsszttAuvAwwBxyCzADBBDDCDDCDDCDDCDDCDDBDDACDzBDyBCxAC" +
        "vyzwzAxzBzBDACDBCDCDDBCDABByBzvAwtzuszsrzrszsszttAvvAwwByxBzyCzzCAzCBACCBDCBDDBDDBDDBDDBDDBCDBCDACDyBCxACwAC" +
        "twxuxzvyzxACzBDABDACDACDABCyBBxBzwAyvAxvAxvAxwByxBzyCBzCCzCCACCACCACCACDACDACDACDACDACDACDACDzBDyBCxACwACvzC" +
        "svwtwyuxzwzByACzBDABDACDACDACCzBCzBCyBByBByCBzCCzCCzCCzCDACDACDACDACDACDACDACDACDACDzCDABDzBDzBCyACwACvzCuzC" +
        "ruvsvxtwyvzBxACyADzBDzBDzBDzBDzBDzBDzBCzBCzBCzBCzBCzBCzBDzBCzBCzBCzBCzBCzBDzBDzBDzBDzBDzBDyBDyACxACvzCuzCuzC"

    /** The "2" on the shuffle button. */
    const val TWO =
        "tutttruspwrlyqgApcCp9Dp7Dp7Dp6Dp6Dp6Dp6Bn5yk4ug3qc3m83k65j66j57j57i57i46h46g45g56j99nggsnmxutBAzDDCDECDEDDED" +
        "tutttruspwrlyqgApcCp9Dp7Dp7Dp6Dp6Dp6Dp6Bn5yk4ug3qc3m83k64j66j57j57i57i46h46g45g56i99nggsnmxutBAzDDCDEDDEDDED" +
        "sttttruspwrkyqgApcCp9Dp7Dp7Dp6Dp6Dp6Dp6Bn5yk4ug3qc3m83k64j66j57j57j57i46h46g45g56i99nffsnmxutBAzDDCDDCDDCDDD" +
        "stsstrtsovrkxqgzpcBp9Co7Do6Do6Dp6Dp6Do6Bn5yj4ug3qc3m83k64j56j56j57j57i56h46g45g56i89mffrmlwssAyyCBBCCBCCBCCB" +
        "rtsssrtsovrkxqgzpcBo8Co7Co6Co6Co6Co6Co6Am5xj4uf3qb3m83k64j56j56j57j57i56h46g45g56i88meeqkkuqqyvvAyyAzyAyyAyz" +
        "qsrrrqsrntqjvpfxobzn8Bn6Bn6Bn5Bn5Bn5Bn5Al4xi3tf3pb3m83k64j55j56j56j56i56i46h45g45h78kbcoghrmmuqqwttwttwttwtt" +
        "prqpqoqpmsoiuoewnaym7zm5Am5Am5Am4Am4Am4yk4wh3se2oa2l73j53i45i56i56i56i46h46h45g45g57j9alddohhqkkrmnsmnsmnsmn" +
        "oqpopopolqnhsndumawl7yl5yl5yl4yl4yl4yl4xj3vh2re2oa2k72i53h45h46i46i46h46h45g45g45g56h78i9akccmefnfgnfgnfgnfg" +
        "nqpnpooolqnisneumawl7xl6xl5yl5yl4yl4yl4wk4ui3rf3oc4l94j75i56i56h56h46h46g45g45f45f45f56g67h88i9ai9bjabi9bi9b" +
        "prrprqqqnrpktogvncwnaxn8yn8yn7yn7yn7yn7xm7vk6ti7qf8od8mb9kaak9aj89i78h57g56f45e45e44e45e55f56f56f57f57f57f57" +
        "suusutstrusovrlxrhyqfzqdzqdzqdzqczqczqcyqcxpcwndulesjfqhgpggofgndelbcj9ah78f56e45e45d45e45e45e45f45f45e35f35" +
        "vxxvxwwwvxwsyvqzvnAulBukBukBujBujBujBujAujAtjyskxrlwqmvonunntmmrkkphimeejbbg88f66e55e45e45f45f45f45f35f35f35" +
        "zBAzAAzAzAzxBzvBztCysCyrCyrCyrCyqCyqCyqCyqCyrBxsBxtAwuzvuyuuxttwrrtooqklnggjcch89f67f56f45f45g45g46h46h46h46" +
        "BDDCDCCCCCCBDCADCzDByDBxDCxDCxDCxDCxDCxDBxDBxDByDBzDBzCBACAABzzAxxyuvvrrrmmnghjcch89g67f56g46h46h46i56i56i56" +
        "DEDDEDDEDDDDDDCEDCEDBEDBEDBEDBEDBEDBEDBEDBEDCEDCDDCDDCDDDDDCDCCCBBBzzzwwvrrrmmnggjbch88g67h56i56i56j56j57j57" +
        "DEDDEDDEDDEDEEDEEDEEDEEDEEDEEDEEDEEEEEEEEEEEEEEEDEEDEEDEDDDDDDDDDDDCCBAAzwwvrrqklmffjabh78h56i56j56j57k67k67" +
        "DDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDEDDEDDDDDEDDEDDDDDDDDDDDDDDDDDDDDDDCCBzzyvvtpppijlddi89h67i56j57k67k67k67" +
        "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBCBBCBBCBBCBBBCBCCCCCCCDDDDDDDDDDDCCBBAyywssrmmnggjabh77i66j56j67k67k67" +
        "yyyyxyyxyyxxyxxyxxyxxyxxyxxyxxyxxyxyyxyyxyyxyyxyyxyzyyAzzBAACBBDCCDDDDDDDDCCAAyvvtppojikcch88h67i66j67k67k67" +
        "vuuvuuvuuvttvttvtsvssvssvtsvtsvtsvtsvtsvtsvtswttwttwttyvuzxwBzyCBADCCDDDDDCCCBzxxurrplkleei99h67i66j67k67k67" +
        "rrrrqrrqrrpqrooronrnmsnlsoltoltoltomtomtomtomtomuomupmwroytrAwuBzyDCBDDCDDDDCCAzyvtsqmmmffi9ah67i56j57k67l67" +
        "oopooponoomnollokjpjhpjgrjfskfskftkftkftkfslgslgslgtlgunixrmzuqByvDBADDCDDDDDCAAzwutrnnmggjaah67i56j57k67l67" +
        "moonnonnnmllmjjmhgngdogbqgashatiatiatiatiatiatiatiatjbuldwphytnBxtDBzDDCDDDDDCAAzwuurnnmggjaah67i56j57k67l67" +
        "loomoomnnmllljimgfnfboe9qf7sg7uh7vi7vi8vi8vj9vj9vj9vkawmcyqgzumBxtDByDDCDDDDDDAAzwuurnnmggjaah67i56k57k67l67" +
        "lpplpploolmmljjmhfnfcpf9rf7uh7wi7xj8xk9ylaylbymbyncyodzpfAsjBwoCzuDBzDDCDDDCDCAzzwutrnnmggjaai67i56k67l67l67" +
        "lqqmqqmppmoonmlokipifrictibvkbxlbymczndAoeApfAqgAqhAsiBtkBvoCysDAwDCADDCDDDCCCzyyvssqlmmffj9ai67j56k67l67l67" +
        "nssossossprrqppronsnkumivnhxohzphAriBrjBslBtmBunCvoCwpCxqCytDAwDCyDDBDDDDDDCBByxxuqrpkkldei89i67j56k67l67l67" +
        "quuruvrvvsuutttusrvsqxroysnztnAuoBvpCwqCxsDytDyuDzvDAwDAxDByDCADDBDDCDDDDCCBAAxvvtopoiikcci78j67k57k67l67l67" +
        "uxxvxxvyywyyxxxyxwzxwAxvBxuByuCyvCzvDAwDAxDByDBzDCADCADCBDDCDDCDDCDDDDDCCBBAyywssrmmnggkabj77j67k57l67l67m67" +
        "yAAyAAzABABBABBBBBCBACBADBADBzDCADCADCBDCBECBEDCDDCDDCDDDDDDDDDDDDDDDCBBBzzyvvvqprkjofela9k77k67l67l67m67m67" +
        "BCCBCCBCDCDDCDDDDDDDDDDCEDCEDCEDCEDDEDDEDDDDDDDDDDDDDDDDDDDDDDDCCCBBBAzyzwvwsqunlrigpfcoc9na8n87n88n78n78n78" +
        "CDEDDEDDEDDEDDDDEDDDDEDDEDDEDDDDDDDEDDEDDEDDDDDEDDDDDDCDDCCCBBBBAzzyxyvuwsqvomtkhshdsfare9rc8rb8qa9p99p89o89" +
        "DDEDDEDDEDDEDEEDEEDDDDDDDDDDDDDCDDCDCCCCCCCBCBBBBBBAAAAAAzzyzxxywvxttvrpvolulhujeuhbvg9vg8vg8uf9ud9scasbarba" +
        "DDEDDEDDEDDEDEEDDEDDDDCCCCCCBBCABBzABzzAyyzxyzxxywwywvxvuxutwtrvrpupnunkulhujdvibwi9xi8yi8yi8yi9xhawfavfaueb" +
        "DDEDEEDDEDDEDDEDDDCCCBABAzzAxyzwxzvwyuvyttxsswrrwrqvqpvqovpnuolumjtlhtjeuicuhawh8yi7zj6Ak7Ak7Ak8zj9zi9yiayha" +
        "DEEDEEDEEDEEDDECCDBABzyzywwxtuwsswqrwppvnnummulltlktljtkitkgtjftjdtibthauh8wh7xh6yi5zj5zj5Ak5Al6Al7Ak8Ak9Ak9" +
        "DEEDEEDEEDEEDDEBCCzzzywwwttuqqunotlmtkksihrgfrgerfdrfcrfbrfasg9tg8tg8uh7wh6wh5xh5yi4zi3zj3Ak3Ak4Bl5Bl6Cl7Cl7" +
        "DEEDEEDEEDEEDDEBBByyywuvurrsnosllsjjrhgrfeqecqdaqc9qc8rd8se7se7tf6ug6vg5wh5xh4xh4yi3yi3yi2zj2Ak3Bk3Cl4Cl5Dm5" +
        "DDEDDEDEEDEEDDDBBByyywuutqrsnorllrjjrihrgfrfcrebreasease9tf9ug8uh8vh8wi7wi7xj7xj6xi5xi4xi3yi2zj2Ak3Bl3Cl3Dl4" +
        "DDEDDEDDEDEEDDDBBCzzzxwwvttuqrtopunntmltljtkhtjgujfujfvjfvjewkewlexldxmdymdymdymcxlaxk8xj5xi4yi3Aj2Bk3Cl3Cl3" +
        "DDEDDEDDEDEEDDEBCCAAAzyyxwwwuvwttwsswrqwqpwpnwpmwpmxolxolxplyplyplyqkzqkzrkzqkzqiyogxlcxk9xi5xi3zj2Bk2Bk3Cl3" +
        "DDEDDEDDEDDEDDECDDBBCAABAzzzyzzxyzxxzwwzwvzvuzvtzvtzutAusAusAusAusAvsAvrBvrBvrAtpyqlxnhwkbwi7wh4yi2Aj2Bk2Cl2" +
        "DDEDDEDDEDDEDDEDDDCDDCCCCCCCBCBBBBBBBBBBBACAACAzCAzCAzCAzCzzCzzCzyCAyCAyCAyCzxBxvztqxpkvleui8vg4xh2zi2Aj2Bk2" +
        "DDEDDEDDEDDEDEEDEEDEEDDEDDEDDEDDEDDDDDDDDDDDDDDDDDDEDCEDCECCECCECCECCECCECCDCBCzyzvtxqmvlfui8ug4wh2yi2zj2Aj2" +
        "DDEDDEDDEDDEDEEDEEDEEDEEDEEDEEDEEDEEDEEDEDDEDDEDDEDEEDEDDEDDEDDEDDEDDEDDEDDDCCCAAzvuwqnulfth8tg4wg2yh1zi2Aj2"
}
