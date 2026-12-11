package dev.PLACEHOLDER.app.model

data class CommunityPost(
    val id: String,
    val author: String,
    val avatarUrl: String?,
    val text: String,
    val publishedText: String,
    val images: List<String> = emptyList(),
    val poll: List<String> = emptyList(),
    val voteCount: String? = null,
    val likeCount: String = "",
    val commentCount: String = "",
    val liked: Boolean = false,
    val detailParams: String? = null,
    val likeAction: CommunityAction? = null,
    val unlikeAction: CommunityAction? = null,
    val choices: List<CommunityPollChoice> = emptyList(),
    val channelId: String? = null,
    val channelPostsParams: String? = null,
    val detailBrowseId: String = "FEpost_detail",
)

data class CommunityAction(val endpoint: String, val payload: String)
data class CommunityPollChoice(val text: String, val imageUrl: String? = null,
    val percentage: String? = null, val selected: Boolean = false, val action: CommunityAction? = null)
data class CommunityDiscussion(val page: Page<CommentItem>, val initialToken: String?,
    val createAction: CommunityAction? = null)

data class CreatorVideoCard(
    val video: VideoItem,
    val startMs: Long,
    val endMs: Long,
)
