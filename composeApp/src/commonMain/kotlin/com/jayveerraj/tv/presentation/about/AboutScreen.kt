package com.jayveerraj.tv.presentation.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.about_privacy
import com.jayveerraj.tv.resources.go_back
import com.jayveerraj.tv.resources.licences_text
import com.jayveerraj.tv.resources.licences_title
import com.jayveerraj.tv.resources.privacy_connections_title
import com.jayveerraj.tv.resources.privacy_github
import com.jayveerraj.tv.resources.privacy_https
import com.jayveerraj.tv.resources.privacy_intro
import com.jayveerraj.tv.resources.privacy_iptv_org
import com.jayveerraj.tv.resources.privacy_logos
import com.jayveerraj.tv.resources.privacy_permissions
import com.jayveerraj.tv.resources.privacy_permissions_title
import com.jayveerraj.tv.resources.privacy_report
import com.jayveerraj.tv.resources.privacy_storage
import com.jayveerraj.tv.resources.privacy_storage_title
import com.jayveerraj.tv.resources.privacy_streams
import com.jayveerraj.tv.resources.source_code
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val SOURCE_URL = "https://github.com/jayveerraj/TV"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(rootNavController: NavController) {
    val uriHandler = LocalUriHandler.current
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.about_privacy)) },
                navigationIcon = {
                    IconButton(onClick = { rootNavController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.go_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Paragraph(Res.string.privacy_intro)

            Heading(Res.string.privacy_connections_title)
            Bullet(Res.string.privacy_github)
            Bullet(Res.string.privacy_streams)
            Bullet(Res.string.privacy_iptv_org)
            Bullet(Res.string.privacy_report)
            Bullet(Res.string.privacy_logos)
            Bullet(Res.string.privacy_https)

            Heading(Res.string.privacy_storage_title)
            Paragraph(Res.string.privacy_storage)

            Heading(Res.string.privacy_permissions_title)
            Paragraph(Res.string.privacy_permissions)

            Heading(Res.string.licences_title)
            Paragraph(Res.string.licences_text)

            TextButton(onClick = { uriHandler.openUri(SOURCE_URL) }) {
                Text(stringResource(Res.string.source_code))
            }
        }
    }
}

@Composable
private fun Heading(text: StringResource) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun Paragraph(text: StringResource) {
    Text(text = stringResource(text), style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun Bullet(text: StringResource) {
    Text(text = "•  " + stringResource(text), style = MaterialTheme.typography.bodyMedium)
}
