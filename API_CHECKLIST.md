# API request checklist

Use `http://localhost:8080/api/v1` as the base URL and `Content-Type: application/json` for request bodies. Save the IDs returned by each create request rather than assuming ID values. The examples below use skill ID `1`, owner ID `1`, member ID `2` and project ID `1`; replace them with your actual IDs.

1. `POST /skills` with `{"name":"Java","category":"Language"}` → `201`; save `skillId`. `GET /skills` → `200`, includes this skill.
2. Repeat the skill create with name `java` → `409`.
3. `POST /developers` with the following body → `201`; save `developerId` and `createdAt`:

```json
{
  "name": "Owner",
  "email": "owner@example.test",
  "phoneNumber": "10001",
  "bio": "Backend developer",
  "city": "Delhi",
  "yearsOfExperience": 2,
  "skillIds": [1]
}
```

4. `POST /developers` with `{"name":"Member","email":"member@example.test","phoneNumber":"20001","bio":"Contributor","skillIds":[1]}` → `201`; save the second developer's ID.
5. `GET /developers`, `GET /developers/1` → `200`. Responses contain DTO fields and skill IDs, without ownedProjects or enrolledProjects.
6. `GET /developers/search?skill=jAvA` → matching developers; `GET /developers/search?skill=MissingSkill` → `200 []`.
7. Repeat step 3 → `409`. Change only the email → `409` for the duplicate phone. PATCH developer 2 with `{"email":"OWNER@example.test"}` → `409`, and GET confirms their old email remains.
8. `PATCH /developers/1` with `{"city":"Mumbai","name":null}` → `200`; name, email, skillIds and createdAt stay unchanged.
9. `PUT /developers/1` with `{"name":"Updated owner","email":"owner@example.test","phoneNumber":"10001","bio":"Updated profile"}` → `200`; same ID/createdAt, city becomes null, skillIds becomes `[]`.
10. `PATCH /developers/1` with `{"skillIds":[1]}` → `200`.
11. `POST /projects` with the following body → `201`; save projectId, createdAt and member joinedAt:

```json
{
  "title": "DevConnect",
  "description": "Collaboration API",
  "status": "OPEN",
  "ownerId": 1,
  "members": [{"developerId": 2, "memberRole": "CONTRIBUTOR"}]
}
```

12. `GET /projects`, `GET /projects/1` → `200`; ownerId and bounded member DTOs appear, without owner/developer entity graphs.
13. `GET /projects/developer/1` and `/projects/developer/2` include the project once. The owner and enrolled member are both supported.
14. `GET /projects/search?skill=JAVA` includes the project once even when both owner and member have Java; a nonmatching skill returns `200 []`.
15. `PATCH /projects/1` with `{"title":"Updated title","description":null}` → `200`; description, ownerId, members and createdAt stay unchanged.
16. PATCH with `{"members":[{"developerId":2,"memberRole":"MENTOR"}]}` → `200`; joinedAt stays unchanged and role changes.
17. PATCH with the same member twice → `409`. PATCH with `{"ownerId":999999}` → `404`; GET confirms owner and members did not change.
18. `PUT /projects/1` with `{"title":"Replacement","description":"Completed API","status":"COMPLETED","ownerId":2}` → `200`; same projectId/createdAt, members becomes `[]`, and the owner changes.
19. PATCH members back to `[{"developerId":1,"memberRole":"ADMIN"}]`, then PATCH `{"members":[]}` → the member lookup no longer includes this project. PATCH a developer with `{"skillIds":[]}` → removes skill matches for that developer.
20. GET/PUT/PATCH either module at `/999999` → `404`; `/projects/developer/999999` → `404`. Creating a developer with an unknown skill ID or a project with an unknown owner/member ID → `404`.
21. Missing mandatory fields, negative yearsOfExperience, missing skill query parameters, or an invalid status/role → `400`.
22. Restart the application using the same database settings. GET the saved developers/project and search again; fields, timestamps and relationships must match the saved state.
23. `DELETE /projects/1` → `204`; subsequent GET and DELETE → `404`.

The automated HTTP tests execute these checks with isolated databases, including a complete stop/start using a persistent H2 file.
