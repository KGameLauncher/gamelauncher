import de.dasbabypixel.gamelauncher.service.ServiceRegistry

fun main() {
    println("ABC")
    val reg = ServiceRegistry()
    reg.register("abc") {
        "test"
    }

    reg.register("def") {
        "test2"
    }

    val str: String by reg.lookupIdentifier("abc")

    println(str)


}
