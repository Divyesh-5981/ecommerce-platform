# Step 1.1: Repository skeleton

## What we did

We created the parent build file that every service will inherit from. It fixes the Java and library versions in one place. It also refuses to build when someone breaks a rule we care about. There is no service yet.

## Why we did it

Think of a restaurant chain. Head office decides the suppliers and the hygiene rules. Each restaurant cooks its own menu, but none of them picks its own hygiene rules.

The parent `pom.xml` is head office. Each service will be a restaurant.

## How it works

```
spring-boot-starter-parent 4.2.0     tested versions of hundreds of libraries
            |
            v
ecommerce-parent (our pom.xml)       Java 25 + our build checks
            |
            v
catalog-service (step 1.2)           only its own code and dependencies
```

`./mvnw verify` runs the checks in this order:

| When | Tool | Stops the build when |
|---|---|---|
| First | Enforcer | The JDK is not 25, Maven is too old, or a service sets its own library version |
| First | Spotless | Code is not formatted. `./mvnw spotless:apply` fixes it |
| Last | PMD | An exception is swallowed |

**Maven wrapper (`mvnw`):** a small script that downloads the exact Maven version we chose and checks its fingerprint. You, GitHub Actions and any new developer all use the same one.

## We broke every rule on purpose

| What we broke | Result |
|---|---|
| A service set its own library version | Build failed |
| Bad indentation | Build failed |
| Empty `catch` block, even when named `ignored` | Build failed |
| New exception thrown without the original cause | Build failed |
| Built with JDK 26 | Build failed |
| `catch` that returns `0` and hides the problem | **Build passed** |

The last row is a real gap. A tool cannot know whether `0` is a sensible answer. That one stays with tests and review.

**What went wrong on the way:** our first PMD setting had a pattern PMD could not read, so the rule crashed. PMD's Maven plugin hides crashes by default, so the build stayed green. We only noticed because we broke the rule on purpose. Now a crashing rule fails the build.

## Best practice in production?

**Yes.** Most Java teams use a shared parent, a wrapper and automatic checks. At a large company the parent often lives in its own repository.

## Common mistakes

- Adding a version number to a library that Spring Boot already manages.
- Using the Maven installed on your machine instead of `./mvnw`.
- Adding a check and never testing that it can fail.

## Interview angle

**"How do you keep versions the same across many services?"**

"A shared parent build file. Spring Boot gives us a set of versions tested together, and services are not allowed to override them. The build fails if they try. The trade-off is that upgrading the parent affects every service, so we rely on tests when we upgrade."
