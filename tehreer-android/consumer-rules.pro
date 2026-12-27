# Rules for the apps that use the library and are minified.

# The native library registers all native methods when it loads, also those that the app never calls,
# and fails to load if one of them is missing.
-keepclasseswithmembers,includedescriptorclasses class com.mta.tehreer.** {
    native <methods>;
}
