package com.enterprisehub.business.vo;

import java.util.List;

public record AssetDetailVo(AssetVo asset, List<AssetRecordVo> records) {
}
