# Skill: JPA Analyzer

## Purpose
Analyze Spring Boot JPA repositories and services for N+1 problems and missing fetch strategies.

## What to Scan
- All files matching `*Repository.java` — extract every @Query, @OneToMany, @ManyToMany, @ManyToOne
- All files matching `*Service.java` — find every place a child collection is accessed inside a loop

## How to Identify N+1
- Parent entity loaded with findAll() or findBy*
- Child collection (e.g. order.getItems()) accessed inside a for-loop or stream
- No @EntityGraph on the repository method
- FetchType.EAGER on @OneToMany or @ManyToMany — forbidden

## How to Fix N+1
- Add @EntityGraph(attributePaths = {"relationshipName"}) on the repository method
- Replace the plain findAll() call with the new @EntityGraph method
- Never set FetchType.EAGER globally — fix at query level only

## Output Format Per Problem

File: <filename>:<line> Problem: <description> Fix: <annotated code fix> Index to add (if needed): <SQL>


