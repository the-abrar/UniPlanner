package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.NewsEntity
import com.example.ui.components.PeachCanvasBackground
import com.example.ui.components.RiseInBlock
import com.example.ui.components.RoundIconButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.UniIconType
import com.example.ui.theme.UniDimens
import com.example.ui.theme.UniTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(
  newsList: List<NewsEntity>,
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  onArticleClick: (NewsEntity) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  reduceMotion: Boolean = false,
) {
  val colors = UniTheme.colors
  val context = LocalContext.current

  PeachCanvasBackground {
    Box(
      modifier = modifier
        .fillMaxSize()
        .statusBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
      ) {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
          contentPadding = PaddingValues(
            start = UniDimens.ScreenPadding,
            end = UniDimens.ScreenPadding,
            top = 12.dp,
            bottom = 108.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(UniDimens.SectionGap),
        ) {
          // Header
          item {
            RiseInBlock(index = 0, reduceMotion = reduceMotion) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                RoundIconButton(
                  icon = UniIconType.ArrowBack,
                  contentDescription = "Back",
                  onClick = onBack,
                  reduceMotion = reduceMotion,
                  modifier = Modifier.testTag("updates_back_button"),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "OUSL Updates",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "Public news & announcements",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                  )
                }
              }
            }
          }

          if (newsList.isEmpty()) {
            item {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "No updates available offline. Pull down to refresh.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.muted,
                )
              }
            }
          } else {
            items(newsList, key = { it.id }) { article ->
              RiseInBlock(index = 1, reduceMotion = reduceMotion) {
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) {
                      onArticleClick(article)
                      try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(article.link))
                        context.startActivity(intent)
                      } catch (e: Exception) {
                        // ignore
                      }
                    }
                    .testTag("news_item_${article.id.hashCode()}"),
                  shape = RoundedCornerShape(UniDimens.CardRadius),
                  color = colors.surface,
                  shadowElevation = 0.dp,
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(18.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      StatusPill(
                        label = article.pubDate.take(16).ifEmpty { "OUSL News" },
                        tone = if (article.isRead) StatusTone.Neutral else StatusTone.DueSoon,
                      )
                      if (!article.isRead) {
                        Box(
                          modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(colors.navIndicator)
                        )
                      }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                      text = article.title,
                      style = MaterialTheme.typography.titleMedium,
                      color = colors.ink,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                      text = article.summary,
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.muted,
                      maxLines = 3,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
