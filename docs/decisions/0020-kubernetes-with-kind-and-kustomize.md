# 0020. Kubernetes with kind and Kustomize

**Status:** Accepted, 17 December 2026

**Chosen:** Kubernetes 1.37 in [kind](https://kind.sigs.k8s.io/) 0.33, with one control node and two workers. The files are plain YAML, put together by Kustomize, which is part of `kubectl`.

**Also considered:** Docker Desktop's own Kubernetes, minikube and k3d. For the files: Helm.

**Why kind:** it is a small program that starts each node as a Docker container. The same cluster runs on GitHub in our pipeline, and one command deletes it. It is built to test Kubernetes itself, so it is the original and not a smaller variant like k3d.

**Why two workers:** with one, we could not show what happens when a machine goes away. Both run on the same computer, so this is practice and no real protection.

**Why 1.37 and not 1.38:** 1.38 came out yesterday. [AWS supports 1.37](https://docs.aws.amazon.com/eks/latest/userguide/kubernetes-versions.html) until December 2027, so Phase 9 can use the same version.

**Why not Helm:** Helm is for software that strangers install with their own settings. It puts a template language into YAML, and such files are hard to read. We have one shop and two places for it. If we had to offer the shop to others, we would choose Helm.

**Why no Ingress:** an Ingress sends requests from outside to the right service. Our gateway already does that, and it checks the login and the limits. On AWS, a load balancer stands in front of the gateway.

**Why our own files for Postgres and Kafka and no operator:** an operator is a program that runs a database for you, with copies and backups. Examples are CloudNativePG and Strimzi. In production we would use one, or a managed service. For one local copy it would cost more memory than the database itself.
