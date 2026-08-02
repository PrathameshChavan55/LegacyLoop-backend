// Neutral demo feed content.
//   docker exec -i ll-mongodb mongosh legacyloop_feed -u legacyloop -p <password> \
//     --authenticationDatabase legacyloop_feed < scripts/mongo/03-seed-demo-posts.js
//
// Author ids must match the registered users (see seed-demo-data.sql for the assumed order).

const now = new Date();
const hoursAgo = (h) => new Date(now.getTime() - h * 3600 * 1000);

db.posts.insertMany([
    {
        authorId: NumberLong(7),
        content: "Career fair next Thursday, 10:00 to 16:00 in the main hall. Bring a printed resume and check your ATS score beforehand. #careerfair",
        mediaUrls: [],
        hashtags: ["careerfair"],
        type: "ANNOUNCEMENT",
        pinned: true,
        likeCount: 12,
        commentCount: 0,
        deleted: false,
        createdAt: hoursAgo(3),
        updatedAt: hoursAgo(3)
    },
    {
        authorId: NumberLong(5),
        content: "We are hiring software engineers at TechNova. Apply through the portal and I will review referral requests this weekend. #hiring #java",
        mediaUrls: [],
        hashtags: ["hiring", "java"],
        type: "POST",
        pinned: false,
        likeCount: 24,
        commentCount: 0,
        deleted: false,
        createdAt: hoursAgo(6)
    },
    {
        authorId: NumberLong(7),
        content: "Resume review workshop on Friday. Bring a draft; we will go through ATS scoring and what recruiters actually filter on. #resumereview #workshop",
        mediaUrls: [],
        hashtags: ["resumereview", "workshop"],
        type: "POST",
        pinned: false,
        likeCount: 15,
        commentCount: 0,
        deleted: false,
        createdAt: hoursAgo(12)
    },
    {
        authorId: NumberLong(6),
        content: "Tip for frontend interviews: they care more about how you reason about re-renders than about memorising hook signatures. #react #interview",
        mediaUrls: [],
        hashtags: ["react", "interview"],
        type: "POST",
        pinned: false,
        likeCount: 18,
        commentCount: 0,
        deleted: false,
        createdAt: hoursAgo(20)
    },
    {
        authorId: NumberLong(2),
        content: "Finished my microservices project today: service registry, gateway, message broker, the lot. Happy to share notes. #springboot #microservices",
        mediaUrls: [],
        hashtags: ["springboot", "microservices"],
        type: "POST",
        pinned: false,
        likeCount: 9,
        commentCount: 0,
        deleted: false,
        createdAt: hoursAgo(30)
    }
]);

print("Seeded " + db.posts.countDocuments() + " posts");
