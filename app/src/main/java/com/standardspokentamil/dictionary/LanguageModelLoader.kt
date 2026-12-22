package com.standardspokentamil.dictionary

import android.content.res.AssetManager
import android.util.Log
import java.io.IOException

object LanguageModelLoader {

    const val ASSET_NAME = "language_model.tsv"

    private const val TAG = "LanguageModelLoader"

    /** Reads the model shipped with the app; without a readable one the keyboard works, but suggests nothing. */
    fun load(assets: AssetManager): LanguageModel = try {
        assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).useLines { LanguageModel.parse(it) }
    } catch (e: IOException) {
        Log.e(TAG, "Could not read $ASSET_NAME", e)
        LanguageModel.EMPTY
    } catch (e: LanguageModel.FormatException) {
        Log.e(TAG, "Could not read $ASSET_NAME", e)
        LanguageModel.EMPTY
    }
}
