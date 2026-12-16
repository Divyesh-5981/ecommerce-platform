# 0003. One repository, built with Maven

**Status:** Accepted, 15 December 2026

**Chosen:** all services in one repository, with a parent Maven file that fixes shared versions. Each service still builds and deploys on its own.

**Also considered:** one repository per service, and Gradle.

**Why one repository:** one developer, one place to read, and a change that touches two services is one commit. Separate repositories help when separate teams need separate access and release rhythms.

**Why Maven:** it is strict and predictable, so there is less build code to learn. Gradle is faster on large builds, which we do not have.

**Limit we set:** no shared library of business classes. It would tie the services back together.
