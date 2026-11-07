package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class DecoyArticle(
  val category: String,
  val title: String,
  val snippet: String,
  val readTime: String
)

@Composable
fun DecoyScreen(
  onReturnToVeritas: () -> Unit
) {
  val decoyArticles = listOf(
    DecoyArticle(
      category = "GLOBAL ECONOMY",
      title = "Central Banks Signal Stabilization in Global Trade Corridors",
      snippet = "Maritime shipment indices report a 4.2% normalization following infrastructure upgrades along regional transport channels.",
      readTime = "4 min read"
    ),
    DecoyArticle(
      category = "SCIENCE & TECH",
      title = "Next-Generation Solar Photovoltaics Reach Commercial Thresholds",
      snippet = "Perovskite tandem cells demonstrate 32% laboratory efficiency in extended ambient temperature stress evaluations.",
      readTime = "3 min read"
    ),
    DecoyArticle(
      category = "METROPOLITAN",
      title = "Municipal Park Expansion Approved for Downtown Waterfront",
      snippet = "City planners finalize greenway corridor linking east residential districts with the historical cultural precinct.",
      readTime = "5 min read"
    ),
    DecoyArticle(
      category = "ARCHAEOLOGY",
      title = "Mediterranean Excavations Uncover Bronze Age Maritime Harbor",
      snippet = "Submerged stone masonry offers insight into ancient Aegean merchant routes and ceramic exchange systems.",
      readTime = "6 min read"
    )
  )

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFFF8F9FA))
      .statusBarsPadding()
      .navigationBarsPadding()
  ) {
    // Decoy Newspaper Masthead
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(Color.White)
        .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Newspaper,
            contentDescription = null,
            tint = Color(0xFF1E293B),
            modifier = Modifier.size(24.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "THE DAILY CHRONICLE",
              fontFamily = FontFamily.Serif,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
              color = Color(0xFF0F172A),
              letterSpacing = 1.sp
            )
            Text(
              text = "Morning Edition • Free Press Digest",
              fontSize = 10.sp,
              color = Color(0xFF64748B)
            )
          }
        }

        // Discreet Return to Veritas button
        IconButton(
          onClick = onReturnToVeritas,
          modifier = Modifier
            .size(36.dp)
            .testTag("exit_decoy_button")
        ) {
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "Return to Secure Vault",
            tint = Color(0xFF94A3B8),
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }

    androidx.compose.material3.HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)

    // Weather & Date Strip
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(Color(0xFFF1F5F9))
        .padding(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Friday, October 30, 2026",
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF475569)
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.WbSunny,
          contentDescription = null,
          tint = Color(0xFFD97706),
          modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "68°F Partly Cloudy",
          fontSize = 11.sp,
          color = Color(0xFF475569)
        )
      }
    }

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = Color.White),
          shape = RoundedCornerShape(8.dp),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "TOP STORY",
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF2563EB),
              letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Regional Agricultural Consortium Adopts Water-Conservation Protocol",
              fontFamily = FontFamily.Serif,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF0F172A),
              lineHeight = 24.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "State water authorities and regional farm cooperatives announced a landmark agreement to reduce canal diversions by 15% through precision drip irrigation infrastructure.",
              fontSize = 13.sp,
              color = Color(0xFF334155),
              lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Staff Correspondent • 5 min read",
                fontSize = 11.sp,
                color = Color(0xFF64748B)
              )
              Row {
                Icon(
                  Icons.Default.BookmarkBorder,
                  contentDescription = null,
                  tint = Color(0xFF64748B),
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Icon(
                  Icons.Default.Share,
                  contentDescription = null,
                  tint = Color(0xFF64748B),
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }
      }

      items(decoyArticles) { article ->
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = Color.White),
          shape = RoundedCornerShape(8.dp),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = article.category,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF475569),
              letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = article.title,
              fontFamily = FontFamily.Serif,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF0F172A)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = article.snippet,
              fontSize = 12.sp,
              color = Color(0xFF334155),
              lineHeight = 17.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = article.readTime,
              fontSize = 10.sp,
              color = Color(0xFF94A3B8)
            )
          }
        }
      }
    }
  }
}
